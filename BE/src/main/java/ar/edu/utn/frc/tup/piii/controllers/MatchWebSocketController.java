package ar.edu.utn.frc.tup.piii.controllers;

import ar.edu.utn.frc.tup.piii.dtos.matches.ws.ActionRejectedMessage;
import ar.edu.utn.frc.tup.piii.dtos.matches.ws.ErrorCode;
import ar.edu.utn.frc.tup.piii.dtos.matches.ws.PlayerActionMessage;
import ar.edu.utn.frc.tup.piii.engine.GameEngine;
import ar.edu.utn.frc.tup.piii.engine.action.PlayerAction;
import ar.edu.utn.frc.tup.piii.engine.action.ValidationResult;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.entities.match.MatchEntity;
import ar.edu.utn.frc.tup.piii.entities.match.MatchPlayerEntity;
import ar.edu.utn.frc.tup.piii.entities.match.MatchStatus;
import ar.edu.utn.frc.tup.piii.entities.match.PlayerSlot;
import ar.edu.utn.frc.tup.piii.mappers.MatchActionMessageMapper;
import ar.edu.utn.frc.tup.piii.repositories.match.MatchPlayerRepository;
import ar.edu.utn.frc.tup.piii.repositories.match.MatchRepository;
import ar.edu.utn.frc.tup.piii.services.MatchStateService;
import ar.edu.utn.frc.tup.piii.services.exceptions.MalformedActionException;
import java.security.Principal;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;

/**
 * Entrypoint for in-flight match actions over STOMP (#216): receives a {@link
 * PlayerActionMessage} on {@code /app/match/{id}/action}, validates the actor
 * is one of the match's two participants, dispatches it to the {@link
 * GameEngine}, and surfaces rejections on the sender's {@code /user/queue/errors}.
 *
 * <p>The controller deliberately does NOT broadcast the resulting state or
 * persist the snapshot. Those are the listeners of the engine's Observer that
 * #218 (transport publisher) and #221 (persistence listener) will hang off the
 * {@code MatchEventPublisher}. Keeping the controller fine-grained ensures the
 * broker thread is only loaded with CPU work (rule validation + state mutation)
 * — every I/O-bound step lives behind the Observer's async commit boundary.</p>
 *
 * <p>The {@code Principal} on the STOMP session was bound by the {@code
 * JwtChannelInterceptor} (#215) during the CONNECT frame; its name is the
 * authenticated user id. The {@code actor} field on the {@link
 * PlayerActionMessage} is never read — even if the FE sends it, the controller
 * always derives the {@link Player} from the user's {@link PlayerSlot} in the
 * match, so a client cannot move on behalf of their opponent.</p>
 */
@Controller
@RequiredArgsConstructor
@Slf4j
public class MatchWebSocketController {

    private final MatchRepository matchRepository;
    private final MatchPlayerRepository matchPlayerRepository;
    private final MatchStateService matchStateService;
    private final MatchActionMessageMapper actionMapper;
    private final GameEngine gameEngine;
    private final SimpMessagingTemplate messagingTemplate;

    @MessageMapping("/match/{matchId}/action")
    public void onAction(@DestinationVariable Long matchId,
                         @Payload PlayerActionMessage message,
                         Principal principal) {
        Long userId = resolveUserId(principal);
        if (userId == null) {
            // Defensive: an authenticated CONNECT should always bind a userId
            // Principal, but we never want a NullPointerException to bubble
            // back as a STOMP ERROR with a stack trace.
            log.warn("WS action without principal on /match/{}/action", matchId);
            return;
        }

        Optional<MatchEntity> maybeMatch = matchRepository.findById(matchId);
        if (maybeMatch.isEmpty()) {
            sendRejection(userId, matchId, message, ErrorCode.MATCH_NOT_FOUND,
                    "La partida " + matchId + " no existe.");
            return;
        }
        MatchEntity match = maybeMatch.get();

        List<MatchPlayerEntity> players = matchPlayerRepository.findByMatchId(matchId);
        Optional<Player> participant = participantOf(players, userId);
        if (participant.isEmpty()) {
            sendRejection(userId, matchId, message, ErrorCode.NOT_PARTICIPANT,
                    "No sos jugador de la partida " + matchId + ".");
            return;
        }

        if (match.getStatus() != MatchStatus.ACTIVE) {
            sendRejection(userId, matchId, message, ErrorCode.MATCH_NOT_ACTIVE,
                    "La partida no está en curso (estado actual: " + match.getStatus() + ").");
            return;
        }

        GameState state = matchStateService.getLiveState(matchId);
        if (state == null) {
            sendRejection(userId, matchId, message, ErrorCode.MATCH_NOT_ACTIVE,
                    "La partida todavía no tiene estado de juego inicializado.");
            return;
        }

        PlayerAction action;
        try {
            action = actionMapper.toAction(message, participant.get(), state);
        } catch (MalformedActionException ex) {
            sendRejection(userId, matchId, message, ErrorCode.MALFORMED_PAYLOAD, ex.getMessage());
            return;
        }

        ValidationResult result = gameEngine.play(state, action);
        if (!result.valid()) {
            sendRejection(userId, matchId, message, ErrorCode.RULE_VIOLATION, result.errorMessage());
            return;
        }

        // Happy path: the engine already mutated the state and fired its events
        // through the MatchEventPublisher (Observer). #218 will broadcast the
        // new MatchStateDto + events to /topic/match/{id}/events and to each
        // participant's /user/queue/match/{id}/state; #221 will persist the
        // snapshot + append-only log on a separate transactional thread.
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

    private Optional<Player> participantOf(List<MatchPlayerEntity> players, Long userId) {
        return players.stream()
                .filter(p -> p.getUser() != null && userId.equals(p.getUser().getId()))
                .map(p -> p.getSlot() == PlayerSlot.ONE ? Player.ONE : Player.TWO)
                .findFirst();
    }

    private void sendRejection(Long userId, Long matchId, PlayerActionMessage message,
                               ErrorCode errorCode, String reason) {
        String actionType = message == null ? null : message.typeName();
        ActionRejectedMessage payload = ActionRejectedMessage.builder()
                .matchId(matchId)
                .actionType(actionType)
                .errorCode(errorCode)
                .reason(reason)
                .build();
        messagingTemplate.convertAndSendToUser(
                String.valueOf(userId), "/queue/errors", payload);
    }
}
