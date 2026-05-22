package com.nexusai.service;

import com.nexusai.model.ChatMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * Encapsulates all Redis operations for chat session state.
 *
 * Key schema:  session:{sessionId}   →  List<ChatMessage> (JSON)
 *
 * Each write resets the TTL so active sessions stay alive.
 * Inactive sessions expire automatically after nexus.session.ttl-minutes.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RedisSessionStore {

    private static final String KEY_PREFIX = "session:";

    private final RedisTemplate<String, List<ChatMessage>> redisTemplate;

    @Value("${nexus.session.ttl-minutes:60}")
    private long ttlMinutes;

    @Value("${nexus.session.max-messages:100}")
    private int maxMessages;

    // ── Public API ────────────────────────────────────────────────────────────

    /**
     * Initialize an empty session in Redis.
     * Idempotent — safe to call on existing sessions (will not overwrite).
     */
    public void createSession(String sessionId) {
        String key = toKey(sessionId);
        Boolean exists = redisTemplate.hasKey(key);
        if (Boolean.FALSE.equals(exists)) {
            redisTemplate.opsForValue().set(key, new ArrayList<>(), Duration.ofMinutes(ttlMinutes));
            log.debug("Created Redis session: {}", sessionId);
        }
    }

    /**
     * Retrieve the message history for a session.
     * Returns an empty list if the session does not exist or has expired.
     */
    public List<ChatMessage> getHistory(String sessionId) {
        List<ChatMessage> history = redisTemplate.opsForValue().get(toKey(sessionId));
        return history != null ? Collections.unmodifiableList(history) : Collections.emptyList();
    }

    /**
     * Append a message to the session history and reset TTL.
     * Enforces the max-messages cap by evicting the oldest messages (FIFO).
     *
     * @throws IllegalStateException if the session does not exist
     */
    public void appendMessage(String sessionId, ChatMessage message) {
        String key = toKey(sessionId);

        List<ChatMessage> history = Optional
            .ofNullable(redisTemplate.opsForValue().get(key))
            .map(ArrayList::new)
            .orElseThrow(() -> new IllegalStateException("Session not found: " + sessionId));

        history.add(message);

        // Evict oldest messages if cap exceeded (sliding window)
        if (history.size() > maxMessages) {
            history = history.subList(history.size() - maxMessages, history.size());
            log.debug("Session {} exceeded max messages; trimmed to last {}", sessionId, maxMessages);
        }

        // Write back with refreshed TTL
        redisTemplate.opsForValue().set(key, history, Duration.ofMinutes(ttlMinutes));
        log.debug("Appended {} message to session {}; history size={}", message.getRole(), sessionId, history.size());
    }

    /**
     * Delete a session and all its history from Redis.
     */
    public void deleteSession(String sessionId) {
        redisTemplate.delete(toKey(sessionId));
        log.debug("Deleted Redis session: {}", sessionId);
    }

    /**
     * Check whether a session key exists in Redis.
     */
    public boolean sessionExists(String sessionId) {
        return Boolean.TRUE.equals(redisTemplate.hasKey(toKey(sessionId)));
    }

    // ── Private helpers ───────────────────────────────────────────────────────

    private String toKey(String sessionId) {
        return KEY_PREFIX + sessionId;
    }
}
