package com.nexusai.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;
import lombok.Value;

import java.io.Serializable;
import java.time.Instant;

/**
 * Represents a single message in a conversation.
 * Immutable — built via Lombok @Value + @Builder.
 * Stored as JSON in Redis.
 */
@Value
@Builder
public class ChatMessage implements Serializable {

    /** "user" or "assistant" — matches Anthropic API role field */
    String role;

    /** Raw text content */
    String content;

    /** Server-side timestamp for audit / ordering */
    Instant timestamp;

    @JsonCreator
    public ChatMessage(
        @JsonProperty("role")      String role,
        @JsonProperty("content")   String content,
        @JsonProperty("timestamp") Instant timestamp
    ) {
        this.role      = role;
        this.content   = content;
        this.timestamp = timestamp;
    }

    /** Factory helpers */
    public static ChatMessage userMessage(String content) {
        return ChatMessage.builder()
            .role("user")
            .content(content)
            .timestamp(Instant.now())
            .build();
    }

    public static ChatMessage assistantMessage(String content) {
        return ChatMessage.builder()
            .role("assistant")
            .content(content)
            .timestamp(Instant.now())
            .build();
    }
}
