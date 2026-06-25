package ar.edu.utn.frc.tup.piii.controllers;

import ar.edu.utn.frc.tup.piii.dtos.matches.ws.ActionRejectedMessage;
import ar.edu.utn.frc.tup.piii.dtos.matches.ws.MatchChatMessageRequest;
import ar.edu.utn.frc.tup.piii.services.MatchChatService;
import ar.edu.utn.frc.tup.piii.services.MatchChatService.MatchChatResult;
import java.security.Principal;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;

/**
 * STOMP entrypoint for in-match chat messages.
 */
@Controller
@RequiredArgsConstructor
@Slf4j
public class MatchChatWebSocketController {

    private static final String TOPIC_TEMPLATE = "/topic/match/%d/chat";

    private final MatchChatService matchChatService;
    private final SimpMessagingTemplate messagingTemplate;

    @MessageMapping("/match/{matchId}/chat")
    public void onChat(@DestinationVariable Long matchId,
                       @Payload MatchChatMessageRequest message,
                       Principal principal) {
        Long userId = resolveUserId(principal);
        if (userId == null) {
            log.warn("WS chat without principal on /match/{}/chat", matchId);
            return;
        }

        MatchChatResult result = matchChatService.send(matchId, userId, message);
        if (result instanceof MatchChatResult.Accepted accepted) {
            messagingTemplate.convertAndSend(
                    String.format(TOPIC_TEMPLATE, matchId),
                    accepted.message());
        } else if (result instanceof MatchChatResult.Rejected rejected) {
            sendRejection(userId, matchId, rejected);
        }
    }

    private Long resolveUserId(Principal principal) {
        if (principal == null || principal.getName() == null) {
            return null;
        }
        try {
            return Long.valueOf(principal.getName());
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private void sendRejection(Long userId, Long matchId, MatchChatResult.Rejected rejected) {
        ActionRejectedMessage payload = ActionRejectedMessage.builder()
                .matchId(matchId)
                .actionType(rejected.actionType())
                .errorCode(rejected.errorCode())
                .reason(rejected.reason())
                .build();
        messagingTemplate.convertAndSendToUser(
                String.valueOf(userId), "/queue/errors", payload);
    }
}
