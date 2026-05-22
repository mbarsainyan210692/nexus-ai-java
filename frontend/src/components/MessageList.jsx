import { useEffect, useRef } from 'react';

const SUGGESTIONS = [
  { title: 'Summarize a document',  sub: 'Paste text to extract key insights' },
  { title: 'Write & edit code',     sub: 'Debug, refactor, or generate code' },
  { title: 'Draft a memo',          sub: 'Professional writing and editing' },
  { title: 'Analyze data',          sub: 'Interpret tables, CSVs, and trends' },
];

function escapeHtml(s) {
  return s.replace(/&/g,'&amp;').replace(/</g,'&lt;').replace(/>/g,'&gt;');
}

function formatMarkdown(text) {
  text = text.replace(/```(\w*)\n?([\s\S]*?)```/g,
    (_, lang, code) => `<pre><code>${escapeHtml(code.trim())}</code></pre>`);
  text = text.replace(/`([^`]+)`/g, (_, c) => `<code>${escapeHtml(c)}</code>`);
  text = text.replace(/\*\*(.*?)\*\*/g, '<strong>$1</strong>');
  const paras = text.split(/\n\n+/).map(p => `<p>${p.replace(/\n/g,'<br>')}</p>`);
  return paras.join('');
}

function formatTime(iso) {
  return new Date(iso).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });
}

export function MessageList({ messages, isLoading, onSuggestion }) {
  const bottomRef = useRef(null);

  useEffect(() => {
    bottomRef.current?.scrollIntoView({ behavior: 'smooth' });
  }, [messages, isLoading]);

  if (messages.length === 0) {
    return (
      <div className="empty-state">
        <div className="big-icon">
          <LogoIcon />
        </div>
        <h2>How can I help you today?</h2>
        <p>Ask questions, get analysis, write code, or draft content — all in one place.</p>
        <div className="suggestion-grid">
          {SUGGESTIONS.map(s => (
            <button key={s.title} className="suggestion-card" onClick={() => onSuggestion(s.title)}>
              <div className="s-title">{s.title}</div>
              <div className="s-sub">{s.sub}</div>
            </button>
          ))}
        </div>
      </div>
    );
  }

  return (
    <div className="messages">
      {messages.map((m, i) => (
        <div key={i} className="msg-row">
          <div className={`avatar ${m.role}`}>
            {m.role === 'user' ? 'You' : <LogoIcon />}
          </div>
          <div className="msg-content">
            <div className="msg-name">
              {m.role === 'user' ? 'You' : 'Nexus AI'}
              <span className="timestamp">{formatTime(m.timestamp)}</span>
            </div>
            <div
              className="msg-text"
              dangerouslySetInnerHTML={{
                __html: m.role === 'user'
                  ? `<p>${escapeHtml(m.content)}</p>`
                  : formatMarkdown(m.content)
              }}
            />
          </div>
        </div>
      ))}

      {isLoading && (
        <div className="typing-row">
          <div className="avatar assistant"><LogoIcon /></div>
          <div className="msg-content">
            <div className="msg-name">Nexus AI</div>
            <div className="typing-dots">
              <span/><span/><span/>
            </div>
          </div>
        </div>
      )}

      <div ref={bottomRef} />
    </div>
  );
}

function LogoIcon() {
  return (
    <svg viewBox="0 0 24 24" fill="none" stroke="#4f8ef7" strokeWidth="1.8" width="16" height="16">
      <path d="M12 2L2 7l10 5 10-5-10-5zM2 17l10 5 10-5M2 12l10 5 10-5"/>
    </svg>
  );
}
