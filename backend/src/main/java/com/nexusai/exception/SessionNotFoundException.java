package com.nexusai.exception;

/**
 * Thrown when a requested session does not exist in Redis
 * (either never created or TTL has expired).
 */
public class SessionNotFoundException extends RuntimeException {

    private final String sessionId;

    public SessionNotFoundException(String sessionId) {
        super("Session not found or has expired: " + sessionId);
        this.sessionId = sessionId;
    }

    public String getSessionId() {
        return sessionId;
    }
}
