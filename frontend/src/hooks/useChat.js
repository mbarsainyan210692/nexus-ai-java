import { useState, useCallback, useRef } from 'react';
import * as api from '../api/chat';

/**
 * useChat — encapsulates all chat state and operations.
 *
 * Returns:
 *   messages    — array of { role, content, timestamp }
 *   sessionId   — current session ID (null if not started)
 *   isLoading   — true while waiting for backend response
 *   error       — last error message or null
 *   sendMessage — async fn(text: string)
 *   clearChat   — delete session and reset state
 */
export function useChat() {
  const [sessionId, setSessionId]   = useState(null);
  const [messages, setMessages]     = useState([]);
  const [isLoading, setIsLoading]   = useState(false);
  const [error, setError]           = useState(null);

  // Ref so we don't need sessionId in the sendMessage dependency array
  const sessionRef = useRef(null);

  /** Ensure a session exists, creating one lazily on first message. */
  const ensureSession = useCallback(async () => {
    if (sessionRef.current) return sessionRef.current;
    const { sessionId: id } = await api.createSession();
    sessionRef.current = id;
    setSessionId(id);
    return id;
  }, []);

  const sendMessage = useCallback(async (content) => {
    if (!content.trim() || isLoading) return;

    setError(null);
    setIsLoading(true);

    // Optimistically add user message
    const userMsg = { role: 'user', content, timestamp: new Date().toISOString() };
    setMessages(prev => [...prev, userMsg]);

    try {
      const sid = await ensureSession();
      const { reply, timestamp } = await api.sendMessage(sid, content);

      const assistantMsg = { role: 'assistant', content: reply, timestamp };
      setMessages(prev => [...prev, assistantMsg]);
    } catch (err) {
      setError(err.message);
      // Remove the optimistic user message on failure
      setMessages(prev => prev.slice(0, -1));
    } finally {
      setIsLoading(false);
    }
  }, [isLoading, ensureSession]);

  const clearChat = useCallback(async () => {
    if (sessionRef.current) {
      await api.deleteSession(sessionRef.current).catch(() => {});
      sessionRef.current = null;
    }
    setSessionId(null);
    setMessages([]);
    setError(null);
    setIsLoading(false);
  }, []);

  return { messages, sessionId, isLoading, error, sendMessage, clearChat };
}
