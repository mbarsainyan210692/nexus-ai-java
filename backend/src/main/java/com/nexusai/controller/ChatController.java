package com.nexusai.controller;

import com.nexusai.model.ChatDtos.*;
import com.nexusai.service.ChatService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * REST controller for chat operations.
 *
 * Base path: /api/chat
 *
 * Endpoints:
 *   POST   /api/chat/sessions                         — create session
 *   GET    /api/chat/sessions/{sessionId}             — get session history
 *   DELETE /api/chat/sessions/{sessionId}             — delete session
 *   POST   /api/chat/sessions/{sessionId}/messages    — send message
 */
@Slf4j
@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
public class ChatController {

    private final ChatService chatService;

    // ── Session endpoints ─────────────────────────────────────────────────────

    /**
     * Create a new chat session.
     * Returns 201 Created with the new sessionId.
     */
    @PostMapping("/sessions")
    public ResponseEntity<CreateSessionResponse> createSession() {
        log.debug("POST /api/chat/sessions");
        CreateSessionResponse response = chatService.createSession();
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * Retrieve full message history for a session.
     * Returns 200 OK with all messages, or 404 if session not found.
     */
    @GetMapping("/sessions/{sessionId}")
    public ResponseEntity<SessionResponse> getSession(@PathVariable String sessionId) {
        log.debug("GET /api/chat/sessions/{}", sessionId);
        SessionResponse response = chatService.getSession(sessionId);
        return ResponseEntity.ok(response);
    }

    /**
     * Delete a session and its Redis state.
     * Returns 204 No Content.
     */
    @DeleteMapping("/sessions/{sessionId}")
    public ResponseEntity<Void> deleteSession(@PathVariable String sessionId) {
        log.debug("DELETE /api/chat/sessions/{}", sessionId);
        chatService.deleteSession(sessionId);
        return ResponseEntity.noContent().build();
    }

    // ── Message endpoint ──────────────────────────────────────────────────────

    /**
     * Send a user message and receive the AI reply.
     *
     * Flow:
     *  1. Validate request body
     *  2. Append user message to Redis history
     *  3. Call Anthropic with full conversation context
     *  4. Persist and return assistant reply
     *
     * Returns 200 OK with the assistant's reply, or 404 if session not found.
     */
    @PostMapping("/sessions/{sessionId}/messages")
    public ResponseEntity<SendMessageResponse> sendMessage(
        @PathVariable String sessionId,
        @Valid @RequestBody SendMessageRequest request
    ) {
        log.debug("POST /api/chat/sessions/{}/messages", sessionId);
        SendMessageResponse response = chatService.sendMessage(sessionId, request.getContent());
        return ResponseEntity.ok(response);
    }
}
