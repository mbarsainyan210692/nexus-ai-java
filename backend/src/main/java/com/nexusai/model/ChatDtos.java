package com.nexusai.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.Builder;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.List;

/** ──────────────────────────────────────────────────────────────────
 *  Inbound DTOs
 * ────────────────────────────────────────────────────────────────── */

/**
 * POST /api/chat/sessions/{sessionId}/messages
 */
public class ChatDtos {

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SendMessageRequest {

        @NotBlank(message = "Message content must not be blank")
        @Size(max = 4000, message = "Message must be 4000 characters or fewer")
        private String content;
    }

    /** ──────────────────────────────────────────────────────────────
     *  Outbound DTOs
     * ────────────────────────────────────────────────────────────── */

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SendMessageResponse {
        private String     sessionId;
        private String     reply;
        private int        messageCount;
        private Instant    timestamp;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SessionResponse {
        private String            sessionId;
        private List<ChatMessage> messages;
        private int               messageCount;
        private Instant           createdAt;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CreateSessionResponse {
        private String  sessionId;
        private Instant createdAt;
        private String  message;
    }

    /** ──────────────────────────────────────────────────────────────
     *  Anthropic API wire types (internal use by ChatService)
     * ────────────────────────────────────────────────────────────── */

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AnthropicRequest {
        private String              model;
        private int                 max_tokens;
        private String              system;
        private List<AnthropicMsg>  messages;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AnthropicMsg {
        private String role;
        private String content;
    }

    @Data
    public static class AnthropicResponse {
        private List<ContentBlock> content;
        private String             stop_reason;
        private Usage              usage;

        @Data
        public static class ContentBlock {
            private String type;
            private String text;
        }

        @Data
        public static class Usage {
            private int input_tokens;
            private int output_tokens;
        }
    }
}
