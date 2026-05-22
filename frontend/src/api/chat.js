/**
 * api.js — thin wrapper around the Spring Boot REST API.
 * All fetch calls live here; components never call fetch directly.
 */

const BASE = '/api/chat';

async function request(path, options = {}) {
  const res = await fetch(`${BASE}${path}`, {
    headers: { 'Content-Type': 'application/json' },
    ...options,
  });

  if (!res.ok) {
    const err = await res.json().catch(() => ({ message: res.statusText }));
    throw new Error(err.message || `HTTP ${res.status}`);
  }

  // 204 No Content — nothing to parse
  if (res.status === 204) return null;
  return res.json();
}

/** POST /api/chat/sessions → { sessionId, createdAt, message } */
export const createSession = () =>
  request('/sessions', { method: 'POST' });

/** GET /api/chat/sessions/:id → { sessionId, messages, messageCount } */
export const getSession = (sessionId) =>
  request(`/sessions/${sessionId}`);

/** DELETE /api/chat/sessions/:id → null */
export const deleteSession = (sessionId) =>
  request(`/sessions/${sessionId}`, { method: 'DELETE' });

/** POST /api/chat/sessions/:id/messages → { sessionId, reply, messageCount, timestamp } */
export const sendMessage = (sessionId, content) =>
  request(`/sessions/${sessionId}/messages`, {
    method: 'POST',
    body: JSON.stringify({ content }),
  });
