package ar.edu.utn.frc.tup.piii.controllers;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.eq;

import ar.edu.utn.frc.tup.piii.dtos.matches.ws.ActionRejectedMessage;
import ar.edu.utn.frc.tup.piii.dtos.matches.ws.ErrorCode;
import ar.edu.utn.frc.tup.piii.dtos.matches.ws.MatchChatMessageDto;
import ar.edu.utn.frc.tup.piii.dtos.matches.ws.MatchChatMessageRequest;
import ar.edu.utn.frc.tup.piii.services.MatchChatService;
import ar.edu.utn.frc.tup.piii.services.MatchChatService.MatchChatResult;
import java.security.Principal;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.simp.SimpMessagingTemplate;

@ExtendWith(MockitoExtension.class)
class MatchChatWebSocketControllerTest {

    @Mock private MatchChatService matchChatService;
    @Mock private SimpMessagingTemplate messagingTemplate;

    @Test
    void acceptedMessageIsBroadcastToMatchTopic() {
        MatchChatWebSocketController controller = new MatchChatWebSocketController(
                matchChatService, messagingTemplate);
        MatchChatMessageDto dto = new MatchChatMessageDto(
                1L, 7L, 42L, "Ash", "Hola", Instant.parse("2026-06-25T15:00:00Z"));
        when(matchChatService.send(7L, 42L, new MatchChatMessageRequest("Hola")))
                .thenReturn(new MatchChatResult.Accepted(dto));

        controller.onChat(7L, new MatchChatMessageRequest("Hola"), principal("42"));

        verify(messagingTemplate).convertAndSend("/topic/match/7/chat", dto);
    }

    @Test
    void rejectedMessageIsSentToUserQueue() {
        MatchChatWebSocketController controller = new MatchChatWebSocketController(
                matchChatService, messagingTemplate);
        when(matchChatService.send(7L, 42L, new MatchChatMessageRequest("  ")))
                .thenReturn(new MatchChatResult.Rejected(
                        ErrorCode.CHAT_EMPTY_MESSAGE,
                        "El mensaje no puede estar vacío.",
                        "CHAT_MESSAGE"));

        controller.onChat(7L, new MatchChatMessageRequest("  "), principal("42"));

        ArgumentCaptor<ActionRejectedMessage> captor = ArgumentCaptor.forClass(ActionRejectedMessage.class);
        verify(messagingTemplate).convertAndSendToUser(
                eq("42"), eq("/queue/errors"), captor.capture());
        org.assertj.core.api.Assertions.assertThat(captor.getValue().errorCode())
                .isEqualTo(ErrorCode.CHAT_EMPTY_MESSAGE);
    }

    private static Principal principal(String name) {
        return () -> name;
    }
}
