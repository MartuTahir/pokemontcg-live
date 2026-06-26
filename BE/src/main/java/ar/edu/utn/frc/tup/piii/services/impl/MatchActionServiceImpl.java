package ar.edu.utn.frc.tup.piii.services.impl;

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
import ar.edu.utn.frc.tup.piii.match.MatchContext;
import ar.edu.utn.frc.tup.piii.repositories.match.MatchPlayerRepository;
import ar.edu.utn.frc.tup.piii.repositories.match.MatchRepository;
import ar.edu.utn.frc.tup.piii.services.ActionExecutionResult;
import ar.edu.utn.frc.tup.piii.services.MatchActionService;
import ar.edu.utn.frc.tup.piii.services.MatchSetupActionService;
import ar.edu.utn.frc.tup.piii.services.MatchStateNotifier;
import ar.edu.utn.frc.tup.piii.services.MatchStateService;
import ar.edu.utn.frc.tup.piii.services.exceptions.MalformedActionException;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Orchestrates the gates of "play this action" and dispatches to the engine
 * (#216). Extracted from {@code MatchWebSocketController} so the transport
 * stays free of business logic, in line with the project's REST controllers
 * which always delegate to a {@code Service}.
 */
@Service
@RequiredArgsConstructor
public class MatchActionServiceImpl implements MatchActionService {

    private final MatchRepository matchRepository;
    private final MatchPlayerRepository matchPlayerRepository;
    private final MatchStateService matchStateService;
    private final MatchActionMessageMapper actionMapper;
    private final GameEngine gameEngine;
    private final MatchStateNotifier stateNotifier;
    private final MatchSetupActionService setupActionService;

    @Override
    public ActionExecutionResult execute(Long matchId, Long userId, PlayerActionMessage message) {
        String actionType = message == null ? null : message.typeName();

        Optional<MatchEntity> maybeMatch = matchRepository.findById(matchId);
        if (maybeMatch.isEmpty()) {
            return reject(ErrorCode.MATCH_NOT_FOUND,
                    "La partida " + matchId + " no existe.", actionType);
        }
        MatchEntity match = maybeMatch.get();

        List<MatchPlayerEntity> players = matchPlayerRepository.findByMatchId(matchId);
        Optional<Player> participant = participantOf(players, userId);
        if (participant.isEmpty()) {
            return reject(ErrorCode.NOT_PARTICIPANT,
                    "No sos jugador de la partida " + matchId + ".", actionType);
        }

        // Route setup actions to MatchSetupActionService when match is in SETUP.
        if (match.getStatus() == MatchStatus.SETUP && isSetupAction(message)) {
            return setupActionService.handle(matchId, userId, message);
        }

        if (match.getStatus() != MatchStatus.ACTIVE) {
            return reject(ErrorCode.MATCH_NOT_ACTIVE,
                    "La partida no está en curso (estado actual: " + match.getStatus() + ").",
                    actionType);
        }

        GameState state = matchStateService.getLiveState(matchId);
        if (state == null) {
            return reject(ErrorCode.MATCH_NOT_ACTIVE,
                    "La partida todavía no tiene estado de juego inicializado.",
                    actionType);
        }

        PlayerAction action;
        try {
            action = actionMapper.toAction(message, participant.get(), state);
        } catch (MalformedActionException ex) {
            return reject(ErrorCode.MALFORMED_PAYLOAD, ex.getMessage(), actionType);
        }

        // Bind the matchId to this thread so the engine's transport-agnostic
        // Observer listeners (broadcast #218, persistence #221) can recover it:
        // play() publishes events synchronously on this same thread (see
        // MatchContext). Always cleared in finally to avoid thread-pool leakage.
        MatchContext.set(matchId);
        ValidationResult result;
        try {
            result = gameEngine.play(state, action);
        } finally {
            MatchContext.clear();
        }
        if (!result.valid()) {
            return reject(ErrorCode.RULE_VIOLATION, result.errorMessage(), actionType);
        }

        // Happy path: the engine mutated the state and narrated its events via the
        // Observer (#218 MatchEventBroadcaster). Now that the action is fully
        // applied, push the new board to both players once — vs. per engine event,
        // so clients never see a half-resolved board. Persistence (#221) is a
        // separate Observer listener; the notifier is best-effort and swallows its
        // own failures so a transport hiccup never fails an applied action.
        stateNotifier.broadcastState(matchId);
        return new ActionExecutionResult.Accepted();
    }

    // ---- helpers -----------------------------------------------------------

    private static boolean isSetupAction(PlayerActionMessage message) {
        return message instanceof PlayerActionMessage.ChooseSide
                || message instanceof PlayerActionMessage.ChooseStarter
                || message instanceof PlayerActionMessage.PlaceActiveSetup
                || message instanceof PlayerActionMessage.PlaceBenchSetup
                || message instanceof PlayerActionMessage.ConfirmPlacement
                || message instanceof PlayerActionMessage.MulliganBonus;
    }

    private static ActionExecutionResult reject(ErrorCode code, String reason, String actionType) {
        return new ActionExecutionResult.Rejected(code, reason, actionType);
    }

    private static Optional<Player> participantOf(List<MatchPlayerEntity> players, Long userId) {
        return players.stream()
                .filter(p -> p.getUser() != null && userId.equals(p.getUser().getId()))
                .map(p -> p.getSlot() == PlayerSlot.ONE ? Player.ONE : Player.TWO)
                .findFirst();
    }
}
