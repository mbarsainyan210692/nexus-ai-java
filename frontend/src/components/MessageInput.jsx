import { useState, useRef, useEffect } from 'react';

export function MessageInput({ onSend, isLoading, prefill, onPrefillConsumed }) {
  const [value, setValue]   = useState('');
  const textareaRef         = useRef(null);

  // Accept suggestion prefill from parent
  useEffect(() => {
    if (prefill) {
      setValue(prefill);
      onPrefillConsumed();
      textareaRef.current?.focus();
    }
  }, [prefill, onPrefillConsumed]);

  function autoResize() {
    const el = textareaRef.current;
    if (!el) return;
    el.style.height = 'auto';
    el.style.height = Math.min(el.scrollHeight, 200) + 'px';
  }

  function handleChange(e) {
    setValue(e.target.value);
    autoResize();
  }

  function handleKey(e) {
    if (e.key === 'Enter' && !e.shiftKey) {
      e.preventDefault();
      submit();
    }
  }

  function submit() {
    const text = value.trim();
    if (!text || isLoading) return;
    onSend(text);
    setValue('');
    if (textareaRef.current) textareaRef.current.style.height = 'auto';
  }

  const disabled = !value.trim() || isLoading;

  return (
    <div className="input-area">
      <div className="input-box">
        <textarea
          ref={textareaRef}
          rows={1}
          placeholder="Ask anything…"
          value={value}
          onChange={handleChange}
          onKeyDown={handleKey}
        />
        <div className="input-footer">
          <span className="input-meta">{value.length} / 4000</span>
          <button className="send-btn" onClick={submit} disabled={disabled}>
            <svg viewBox="0 0 24 24" fill="white" width="14" height="14">
              <path d="M22 2L11 13M22 2L15 22l-4-9-9-4 20-7z"/>
            </svg>
            Send
          </button>
        </div>
      </div>
      <div className="disclaimer">
        Powered by Spring Boot + Redis · AI by Anthropic
      </div>
    </div>
  );
}
