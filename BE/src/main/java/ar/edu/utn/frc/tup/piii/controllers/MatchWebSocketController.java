package ar.edu.utn.frc.tup.piii.controllers;

import ar.edu.utn.frc.tup.piii.dtos.matches.ws.ActionRejectedMessage;
import ar.edu.utn.frc.tup.piii.dtos.matches.ws.PlayerActionMessage;
import ar.edu.utn.frc.tup.piii.services.ActionExecutionResult;
import ar.edu.utn.frc.tup.piii.services.MatchActionService;
import java.security.Principal;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;

/**
 * STOMP entrypoint for in-flight match actions (#216): translates the WS
 * frame into a {@link MatchActionService#execute} call and, on rejection,
 * surfaces the {@link ActionExecutionResult.Rejected} as an
 * {@link ActionRejectedMessage} on the sender's {@code /user/queue/errors}.
 *
 * <p>The controller is intentionally thin — the gate logic (participant,
 * status, payload, rule violations) and the engine dispatch live in {@link
 * MatchActionService}, so the same orchestration is reusable from any future
 * transport and unit-testable without a WebSocket stack. Pattern matches the
 * project's REST controllers ({@code DeckController}, {@code MatchController}),
 * which always delegate to a service.</p>
 */
@Controller
@RequiredArgsConstructor
@Slf4j
public class MatchWebSocketController {

    private final MatchActionService matchActionService;
    private final SimpMessagingTemplate messagingTemplate;

    @MessageMapping("/match/{matchId}/action")
    public void onAction(@DestinationVariable Long matchId,
                         @Payload PlayerActionMessage message,
                         Principal principal) {
        Long userId = resolveUserId(principal);
        if (userId == null) {
            // Defensive: the JwtChannelInterceptor binds a userId Principal on
            // every authenticated CONNECT — we never want a NullPointerException
            // to bubble back as a STOMP ERROR with a stack trace.
            log.warn("WS action without principal on /match/{}/action", matchId);
            return;
        }

        ActionExecutionResult result = matchActionService.execute(matchId, userId, message);
        if (result instanceof ActionExecutionResult.Rejected rejected) {
            sendRejection(userId, matchId, rejected);
        }
        // Accepted: nothing to send. Broadcasting (#218) and persistence (#221)
        // are listeners of the engine's Observer, not of this controller.
    }

    // ---- helpers -----------------------------------------------------------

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

    private void sendRejection(Long userId, Long matchId,
                               ActionExecutionResult.Rejected rejected) {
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
