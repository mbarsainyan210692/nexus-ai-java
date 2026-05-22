package com.nexusai.service;

import com.nexusai.exception.SessionNotFoundException;
import com.nexusai.model.ChatDtos.*;
import com.nexusai.model.ChatMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.List;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("ChatService")
class ChatServiceTest {

    @Mock RedisSessionStore sessionStore;
    @Mock WebClient         anthropicWebClient;

    @InjectMocks ChatService chatService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(chatService, "model",     "claude-sonnet-4-20250514");
        ReflectionTestUtils.setField(chatService, "maxTokens", 1024);
    }

    // ── createSession ─────────────────────────────────────────────────────────

    @Test
    @DisplayName("createSession returns a non-null UUID and calls sessionStore.createSession")
    void createSession_returnsUuid() {
        CreateSessionResponse response = chatService.createSession();

        assertThat(response.getSessionId()).isNotBlank();
        assertThat(response.getCreatedAt()).isNotNull();
        verify(sessionStore).createSession(response.getSessionId());
    }

    // ── getSession ────────────────────────────────────────────────────────────

    @Test
    @DisplayName("getSession throws SessionNotFoundException when session missing")
    void getSession_notFound_throws() {
        when(sessionStore.sessionExists("missing")).thenReturn(false);

        assertThatThrownBy(() -> chatService.getSession("missing"))
            .isInstanceOf(SessionNotFoundException.class)
            .hasMessageContaining("missing");
    }

    @Test
    @DisplayName("getSession returns history when session exists")
    void getSession_found_returnsHistory() {
        String sessionId = "abc-123";
        List<ChatMessage> history = List.of(ChatMessage.userMessage("Hello"));

        when(sessionStore.sessionExists(sessionId)).thenReturn(true);
        when(sessionStore.getHistory(sessionId)).thenReturn(history);

        SessionResponse response = chatService.getSession(sessionId);

        assertThat(response.getSessionId()).isEqualTo(sessionId);
        assertThat(response.getMessages()).hasSize(1);
        assertThat(response.getMessageCount()).isEqualTo(1);
    }

    // ── deleteSession ─────────────────────────────────────────────────────────

    @Test
    @DisplayName("deleteSession throws when session not found")
    void deleteSession_notFound_throws() {
        when(sessionStore.sessionExists("gone")).thenReturn(false);

        assertThatThrownBy(() -> chatService.deleteSession("gone"))
            .isInstanceOf(SessionNotFoundException.class);
        verify(sessionStore, never()).deleteSession(any());
    }

    @Test
    @DisplayName("deleteSession delegates to sessionStore when found")
    void deleteSession_found_delegates() {
        when(sessionStore.sessionExists("s1")).thenReturn(true);

        chatService.deleteSession("s1");

        verify(sessionStore).deleteSession("s1");
    }

    // ── sendMessage ───────────────────────────────────────────────────────────

    @Test
    @DisplayName("sendMessage throws when session not found")
    void sendMessage_sessionMissing_throws() {
        when(sessionStore.sessionExists("x")).thenReturn(false);

        assertThatThrownBy(() -> chatService.sendMessage("x", "hello"))
            .isInstanceOf(SessionNotFoundException.class);
        verify(sessionStore, never()).appendMessage(any(), any());
    }

    @Test
    @DisplayName("sendMessage appends user message before calling Anthropic")
    void sendMessage_appendsUserMessageFirst() {
        String sessionId = "sess-1";
        when(sessionStore.sessionExists(sessionId)).thenReturn(true);
        when(sessionStore.getHistory(sessionId))
            .thenReturn(List.of(ChatMessage.userMessage("hi")));

        // Mock WebClient chain
        mockAnthropicWebClient("Hello there!");

        chatService.sendMessage(sessionId, "hi");

        ArgumentCaptor<ChatMessage> captor = ArgumentCaptor.forClass(ChatMessage.class);
        verify(sessionStore, atLeast(1)).appendMessage(eq(sessionId), captor.capture());
        ChatMessage firstAppended = captor.getAllValues().get(0);
        assertThat(firstAppended.getRole()).isEqualTo("user");
        assertThat(firstAppended.getContent()).isEqualTo("hi");
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    @SuppressWarnings("unchecked")
    private void mockAnthropicWebClient(String replyText) {
        AnthropicResponse response = new AnthropicResponse();
        AnthropicResponse.ContentBlock block = new AnthropicResponse.ContentBlock();
        block.setType("text");
        block.setText(replyText);
        response.setContent(List.of(block));

        WebClient.RequestBodyUriSpec uriSpec   = mock(WebClient.RequestBodyUriSpec.class);
        WebClient.RequestBodySpec    bodySpec  = mock(WebClient.RequestBodySpec.class);
        WebClient.ResponseSpec       respSpec  = mock(WebClient.ResponseSpec.class);

        when(anthropicWebClient.post()).thenReturn(uriSpec);
        when(uriSpec.bodyValue(any())).thenReturn(bodySpec);
        when(bodySpec.retrieve()).thenReturn(respSpec);
        when(respSpec.onStatus(any(), any())).thenReturn(respSpec);
        when(respSpec.bodyToMono(AnthropicResponse.class)).thenReturn(Mono.just(response));
    }
}
