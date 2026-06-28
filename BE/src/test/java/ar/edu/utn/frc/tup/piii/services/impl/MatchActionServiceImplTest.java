package ar.edu.utn.frc.tup.piii.services.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.edu.utn.frc.tup.piii.dtos.matches.ws.ErrorCode;
import ar.edu.utn.frc.tup.piii.dtos.matches.ws.PlayerActionMessage;
import ar.edu.utn.frc.tup.piii.engine.GameEngine;
import ar.edu.utn.frc.tup.piii.engine.action.EndTurnAction;
import ar.edu.utn.frc.tup.piii.engine.action.PlayerAction;
import ar.edu.utn.frc.tup.piii.engine.action.ValidationResult;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.entities.UserEntity;
import ar.edu.utn.frc.tup.piii.entities.match.MatchEntity;
import ar.edu.utn.frc.tup.piii.entities.match.MatchPlayerEntity;
import ar.edu.utn.frc.tup.piii.entities.match.MatchStatus;
import ar.edu.utn.frc.tup.piii.entities.match.PlayerSlot;
import ar.edu.utn.frc.tup.piii.mappers.MatchActionMessageMapper;
import ar.edu.utn.frc.tup.piii.match.MatchContext;
import ar.edu.utn.frc.tup.piii.repositories.match.MatchPlayerRepository;
import ar.edu.utn.frc.tup.piii.repositories.match.MatchRepository;
import ar.edu.utn.frc.tup.piii.services.ActionExecutionResult;
import ar.edu.utn.frc.tup.piii.services.MatchSetupActionService;
import ar.edu.utn.frc.tup.piii.services.MatchStateNotifier;
import ar.edu.utn.frc.tup.piii.services.MatchStateService;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Focus of #218: the state broadcast happens exactly once on an applied action
 * and never on a rejection. The full WS flow is covered by MatchActionFlowIT.
 */
@ExtendWith(MockitoExtension.class)
class MatchActionServiceImplTest {

    private static final long MATCH_ID = 42L;
    private static final long USER_ID = 10L;

    @Mock private MatchRepository matchRepository;
    @Mock private MatchPlayerRepository matchPlayerRepository;
    @Mock private MatchStateService matchStateService;
    @Mock private MatchActionMessageMapper actionMapper;
    @Mock private GameEngine gameEngine;
    @Mock private MatchStateNotifier stateNotifier;
    @Mock private MatchSetupActionService setupActionService;

    @InjectMocks private MatchActionServiceImpl service;

    @AfterEach
    void clearContext() {
        MatchContext.clear();
    }

    @Test
    @DisplayName("acción válida → engine aplica y se empuja el estado UNA vez")
    void validAction_appliesAndBroadcastsStateOnce() {
        PlayerActionMessage message = new PlayerActionMessage.EndTurn();
        MatchEntity match = mock(MatchEntity.class);
        GameState state = mock(GameState.class);
        PlayerAction action = new EndTurnAction(Player.ONE);
        ValidationResult result = ValidationResult.ok();
        MatchPlayerEntity p1 = playerOf(USER_ID);
        when(p1.getSlot()).thenReturn(PlayerSlot.ONE);
        when(matchRepository.findById(MATCH_ID)).thenReturn(Optional.of(match));
        when(matchPlayerRepository.findByMatchId(MATCH_ID)).thenReturn(List.of(p1));
        when(match.getStatus()).thenReturn(MatchStatus.ACTIVE);
        when(matchStateService.getLiveState(MATCH_ID)).thenReturn(state);
        when(actionMapper.toAction(message, Player.ONE, state)).thenReturn(action);
        when(gameEngine.play(state, action)).thenReturn(result);

        ActionExecutionResult outcome = service.execute(MATCH_ID, USER_ID, message);

        assertThat(outcome).isInstanceOf(ActionExecutionResult.Accepted.class);
        verify(stateNotifier).broadcastState(MATCH_ID);
    }

    @Test
    @DisplayName("acción inválida (RuleValidator) → rechazo y NO se empuja estado")
    void ruleViolation_doesNotBroadcast() {
        PlayerActionMessage message = new PlayerActionMessage.EndTurn();
        MatchEntity match = mock(MatchEntity.class);
        GameState state = mock(GameState.class);
        PlayerAction action = new EndTurnAction(Player.ONE);
        ValidationResult result = ValidationResult.invalid("no es tu turno");
        MatchPlayerEntity p1 = playerOf(USER_ID);
        when(p1.getSlot()).thenReturn(PlayerSlot.ONE);
        when(matchRepository.findById(MATCH_ID)).thenReturn(Optional.of(match));
        when(matchPlayerRepository.findByMatchId(MATCH_ID)).thenReturn(List.of(p1));
        when(match.getStatus()).thenReturn(MatchStatus.ACTIVE);
        when(matchStateService.getLiveState(MATCH_ID)).thenReturn(state);
        when(actionMapper.toAction(message, Player.ONE, state)).thenReturn(action);
        when(gameEngine.play(state, action)).thenReturn(result);

        ActionExecutionResult outcome = service.execute(MATCH_ID, USER_ID, message);

        assertThat(outcome).isInstanceOf(ActionExecutionResult.Rejected.class);
        assertThat(((ActionExecutionResult.Rejected) outcome).errorCode()).isEqualTo(ErrorCode.RULE_VIOLATION);
        verify(stateNotifier, never()).broadcastState(anyLong());
    }

    @Test
    @DisplayName("no participante → rechazo y NO se empuja estado")
    void notParticipant_doesNotBroadcast() {
        PlayerActionMessage message = new PlayerActionMessage.EndTurn();
        MatchEntity match = mock(MatchEntity.class);
        List<MatchPlayerEntity> players = List.of(playerOf(999L));
        when(matchRepository.findById(MATCH_ID)).thenReturn(Optional.of(match));
        when(matchPlayerRepository.findByMatchId(MATCH_ID)).thenReturn(players);

        ActionExecutionResult outcome = service.execute(MATCH_ID, USER_ID, message);

        assertThat(outcome).isInstanceOf(ActionExecutionResult.Rejected.class);
        assertThat(((ActionExecutionResult.Rejected) outcome).errorCode()).isEqualTo(ErrorCode.NOT_PARTICIPANT);
        verify(stateNotifier, never()).broadcastState(anyLong());
    }

    private static MatchPlayerEntity playerOf(long userId) {
        UserEntity user = mock(UserEntity.class);
        when(user.getId()).thenReturn(userId);
        MatchPlayerEntity player = mock(MatchPlayerEntity.class);
        when(player.getUser()).thenReturn(user);
        return player;
    }
}
