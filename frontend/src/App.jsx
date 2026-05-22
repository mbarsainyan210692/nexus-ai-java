import { useState, useCallback } from 'react';
import { useChat } from './hooks/useChat';
import { MessageList } from './components/MessageList';
import { MessageInput } from './components/MessageInput';

export default function App() {
  const { messages, sessionId, isLoading, error, sendMessage, clearChat } = useChat();
  const [prefill, setPrefill]   = useState('');
  const [sidebarOpen]           = useState(true);

  const handleSuggestion = useCallback((text) => {
    setPrefill(text);
  }, []);

  const title = messages.length > 0
    ? messages[0].content.slice(0, 48)
    : 'New conversation';

  const exchanges = Math.floor(messages.length / 2);
  const meta = messages.length === 0
    ? 'Ready'
    : isLoading
    ? 'Thinking…'
    : `${exchanges} exchange${exchanges !== 1 ? 's' : ''}`;

  return (
    <>
      {/* Top bar */}
      <div className="topbar">
        <div className="logo">
          <div className="logo-icon">
            <svg viewBox="0 0 24 24" fill="none" stroke="white" strokeWidth="2" width="16" height="16">
              <path d="M12 2L2 7l10 5 10-5-10-5zM2 17l10 5 10-5M2 12l10 5 10-5"/>
            </svg>
          </div>
          Nexus AI <span className="logo-sub">Enterprise</span>
        </div>
        <div className="topbar-right">
          <span className="model-badge">Spring Boot + Redis</span>
          <div className="status-dot" title={sessionId ? `Session: ${sessionId}` : 'No session'} />
        </div>
      </div>

      <div className="layout">
        {/* Sidebar */}
        {sidebarOpen && (
          <div className="sidebar">
            <button className="new-chat-btn" onClick={clearChat}>
              <svg viewBox="0 0 24 24" fill="white" width="15" height="15">
                <path d="M12 5v14M5 12h14"/>
              </svg>
              New conversation
            </button>

            <div className="sidebar-section">Session</div>

            {sessionId ? (
              <div className="sidebar-item active">
                <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" width="15" height="15">
                  <path d="M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z"/>
                </svg>
                <span className="item-label">{title}</span>
                <span className="item-time">Live</span>
              </div>
            ) : (
              <div className="sidebar-item" style={{ opacity: 0.4, cursor: 'default' }}>
                No active session
              </div>
            )}

            {sessionId && (
              <>
                <div className="sidebar-section" style={{ marginTop: 8 }}>Debug</div>
                <div style={{ padding: '4px 10px', fontSize: 10, fontFamily: 'var(--mono)', color: 'var(--muted2)', wordBreak: 'break-all' }}>
                  {sessionId}
                </div>
              </>
            )}
          </div>
        )}

        {/* Main */}
        <div className="main">
          <div className="chat-header">
            <div>
              <div className="chat-title">{title}</div>
              <div className="chat-meta">{meta}</div>
            </div>
            <div className="header-actions">
              <button className="icon-btn" title="Clear chat" onClick={clearChat}>
                <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" width="15" height="15">
                  <path d="M3 6h18M8 6V4h8v2M19 6l-1 14H6L5 6"/>
                </svg>
              </button>
            </div>
          </div>

          <div style={{ flex: 1, overflow: 'hidden', display: 'flex', flexDirection: 'column' }}>
            <MessageList
              messages={messages}
              isLoading={isLoading}
              onSuggestion={handleSuggestion}
            />
          </div>

          {error && (
            <div className="error-banner">
              <strong>Error:</strong> {error}
            </div>
          )}

          <MessageInput
            onSend={sendMessage}
            isLoading={isLoading}
            prefill={prefill}
            onPrefillConsumed={() => setPrefill('')}
          />
        </div>
      </div>
    </>
  );
}
