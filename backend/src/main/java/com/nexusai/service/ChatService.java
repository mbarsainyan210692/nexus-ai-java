package com.nexusai.service;

import com.nexusai.exception.SessionNotFoundException;
import com.nexusai.model.ChatDtos.*;
import com.nexusai.model.ChatMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Core business logic for the chat feature.
 *
 * Responsibilities:
 *  1. Session lifecycle (create / retrieve / delete)
 *  2. Message validation and persistence via RedisSessionStore
 *  3. Building and executing Anthropic API requests
 *  4. Mapping API responses back to domain objects
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ChatService {

    private static final String SYSTEM_PROMPT =
        "You are Nexus AI, a professional enterprise assistant. " +
        "Be concise, accurate, and helpful. Use markdown formatting " +
        "for code blocks and structured content when appropriate.";

    private final RedisSessionStore sessionStore;
    private final WebClient         anthropicWebClient;

    @Value("${anthropic.api.model}")
    private String model;

    @Value("${anthropic.api.max-tokens}")
    private int maxTokens;

    // ── Session management ────────────────────────────────────────────────────

    /**
     * Create a new session and return its ID.
     */
    public CreateSessionResponse createSession() {
        String sessionId = UUID.randomUUID().toString();
        sessionStore.createSession(sessionId);
        log.info("Created session: {}", sessionId);

        return CreateSessionResponse.builder()
            .sessionId(sessionId)
            .createdAt(Instant.now())
            .message("Session created. You may now send messages.")
            .build();
    }

    /**
     * Retrieve full message history for a session.
     *
     * @throws SessionNotFoundException if the session has expired or never existed
     */
    public SessionResponse getSession(String sessionId) {
        assertSessionExists(sessionId);

        List<ChatMessage> history = sessionStore.getHistory(sessionId);

        return SessionResponse.builder()
            .sessionId(sessionId)
            .messages(history)
            .messageCount(history.size())
            .createdAt(history.isEmpty() ? Instant.now() : history.get(0).getTimestamp())
            .build();
    }

    /**
     * Delete a session and all its history.
     *
     * @throws SessionNotFoundException if the session does not exist
     */
    public void deleteSession(String sessionId) {
        assertSessionExists(sessionId);
        sessionStore.deleteSession(sessionId);
        log.info("Deleted session: {}", sessionId);
    }

    // ── Message handling ──────────────────────────────────────────────────────

    /**
     * Process a user message:
     *  1. Persist the user message to Redis
     *  2. Build full conversation history and call Anthropic
     *  3. Persist the assistant reply to Redis
     *  4. Return the reply DTO
     *
     * @throws SessionNotFoundException if the session has expired
     * @throws RuntimeException         on Anthropic API errors
     */
    public SendMessageResponse sendMessage(String sessionId, String userContent) {
        assertSessionExists(sessionId);

        // Persist user message
        ChatMessage userMsg = ChatMessage.userMessage(userContent);
        sessionStore.appendMessage(sessionId, userMsg);

        // Build message list for Anthropic (strip our metadata fields)
        List<ChatMessage> history  = sessionStore.getHistory(sessionId);
        List<AnthropicMsg> apiMsgs = history.stream()
            .map(m -> AnthropicMsg.builder()
                .role(m.getRole())
                .content(m.getContent())
                .build())
            .collect(Collectors.toList());

        // Call Anthropic (blocking — acceptable for REST endpoint)
        String replyText = callAnthropic(apiMsgs);

        // Persist assistant reply
        ChatMessage assistantMsg = ChatMessage.assistantMessage(replyText);
        sessionStore.appendMessage(sessionId, assistantMsg);

        List<ChatMessage> updatedHistory = sessionStore.getHistory(sessionId);
        log.info("Session {} — replied ({} total messages)", sessionId, updatedHistory.size());

        return SendMessageResponse.builder()
            .sessionId(sessionId)
            .reply(replyText)
            .messageCount(updatedHistory.size())
            .timestamp(assistantMsg.getTimestamp())
            .build();
    }

    // ── Anthropic API ─────────────────────────────────────────────────────────

    /**
     * Execute a synchronous call to the Anthropic Messages API.
     *
     * Uses WebClient in blocking mode here because our controller is MVC (not
     * reactive). If you migrate to Spring WebFlux, swap .block() for a Mono chain.
     */
    private String callAnthropic(List<AnthropicMsg> messages) {
        AnthropicRequest requestBody = AnthropicRequest.builder()
            .model(model)
            .max_tokens(maxTokens)
            .system(SYSTEM_PROMPT)
            .messages(messages)
            .build();

        log.debug("Calling Anthropic API with {} messages", messages.size());

        AnthropicResponse response = anthropicWebClient
            .post()
            .bodyValue(requestBody)
            .retrieve()
            .onStatus(HttpStatusCode::is4xxClientError, clientResponse ->
                clientResponse.bodyToMono(String.class)
                    .flatMap(body -> Mono.error(
                        new RuntimeException("Anthropic client error: " + body))))
            .onStatus(HttpStatusCode::is5xxServerError, clientResponse ->
                clientResponse.bodyToMono(String.class)
                    .flatMap(body -> Mono.error(
                        new RuntimeException("Anthropic server error: " + body))))
            .bodyToMono(AnthropicResponse.class)
            .block();

        if (response == null || response.getContent() == null || response.getContent().isEmpty()) {
            throw new RuntimeException("Empty response from Anthropic API");
        }

        return response.getContent().stream()
            .filter(block -> "text".equals(block.getType()))
            .map(AnthropicResponse.ContentBlock::getText)
            .findFirst()
            .orElseThrow(() -> new RuntimeException("No text block in Anthropic response"));
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private void assertSessionExists(String sessionId) {
        if (!sessionStore.sessionExists(sessionId)) {
            throw new SessionNotFoundException(sessionId);
        }
    }
}
