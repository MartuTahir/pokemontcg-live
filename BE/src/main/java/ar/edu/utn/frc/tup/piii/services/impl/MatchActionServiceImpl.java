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
import ar.edu.utn.frc.tup.piii.repositories.match.MatchPlayerRepository;
import ar.edu.utn.frc.tup.piii.repositories.match.MatchRepository;
import ar.edu.utn.frc.tup.piii.services.ActionExecutionResult;
import ar.edu.utn.frc.tup.piii.services.MatchActionService;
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

        ValidationResult result = gameEngine.play(state, action);
        if (!result.valid()) {
            return reject(ErrorCode.RULE_VIOLATION, result.errorMessage(), actionType);
        }

        // Happy path: the engine already mutated the state and published its
        // events via the Observer. Broadcasting (#218) and persistence (#221)
        // are listeners on the publisher, not this service's responsibility.
        return new ActionExecutionResult.Accepted();
    }

    // ---- helpers -----------------------------------------------------------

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
