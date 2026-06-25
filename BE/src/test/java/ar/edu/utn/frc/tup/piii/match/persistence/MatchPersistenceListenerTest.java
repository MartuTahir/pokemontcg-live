package ar.edu.utn.frc.tup.piii.match.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import ar.edu.utn.frc.tup.piii.engine.event.MatchEvent;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEventType;
import ar.edu.utn.frc.tup.piii.engine.event.PrizeTakenEvent;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.mappers.MatchEventMessageMapper;
import ar.edu.utn.frc.tup.piii.match.MatchContext;
import ar.edu.utn.frc.tup.piii.services.MatchStateService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.context.ApplicationEventPublisher;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.SimpleTransactionStatus;

class MatchPersistenceListenerTest {

    private static final long MATCH_ID = 42L;
    private static final int TURN = 3;

    private MatchEventPublisher publisher;
    private MatchStateService matchStateService;
    private ApplicationEventPublisher applicationEventPublisher;
    private PlatformTransactionManager transactionManager;
    private MatchPersistenceListener listener;

    @BeforeEach
    void setUp() {
        publisher = mock(MatchEventPublisher.class);
        matchStateService = mock(MatchStateService.class);
        applicationEventPublisher = mock(ApplicationEventPublisher.class);
        transactionManager = mock(PlatformTransactionManager.class);
        listener = new MatchPersistenceListener(
                publisher, matchStateService, new MatchEventMessageMapper(),
                new ObjectMapper(), applicationEventPublisher, transactionManager);
    }

    @AfterEach
    void clearContext() {
        MatchContext.clear();
    }

    /** Makes the TransactionTemplate run its callback against a no-op transaction. */
    private void givenActiveTransaction() {
        when(transactionManager.getTransaction(any())).thenReturn(new SimpleTransactionStatus());
    }

    @Test
    @DisplayName("register() se suscribe como listener del publisher del engine")
    void register_subscribesToPublisher() {
        listener.register();

        verify(publisher).register(listener);
    }

    @Test
    @DisplayName("con match bindeado: snapshot + log del evento en una sola transacción")
    void withBoundMatch_persistsSnapshotAndLog() {
        givenActiveTransaction();
        GameState state = mock(GameState.class);
        when(state.getTurnNumber()).thenReturn(TURN);
        when(matchStateService.getLiveState(MATCH_ID)).thenReturn(state);

        MatchContext.set(MATCH_ID);
        listener.onMatchEvent(new PrizeTakenEvent(Player.ONE, 3));

        verify(matchStateService).persistSnapshot(MATCH_ID, state);
        ArgumentCaptor<String> payload = ArgumentCaptor.forClass(String.class);
        verify(matchStateService).appendLog(eq(MATCH_ID), eq(TURN), eq("PRIZE_TAKEN"), payload.capture());
        assertThat(payload.getValue()).contains("PRIZE_TAKEN");
    }

    @Test
    @DisplayName("sin match bindeado: skip total (no toca persistencia ni transacción)")
    void withoutBoundMatch_skips() {
        listener.onMatchEvent(new PrizeTakenEvent(Player.ONE, 3));

        verifyNoInteractions(matchStateService, transactionManager);
    }

    @Test
    @DisplayName("sin estado vivo: skip (no abre transacción ni persiste)")
    void withoutLiveState_skips() {
        when(matchStateService.getLiveState(MATCH_ID)).thenReturn(null);

        MatchContext.set(MATCH_ID);
        listener.onMatchEvent(new PrizeTakenEvent(Player.ONE, 3));

        verify(matchStateService, never()).persistSnapshot(any(), any());
        verify(matchStateService, never()).appendLog(any(), anyInt(), any(), any());
        verifyNoInteractions(transactionManager);
    }

    @Test
    @DisplayName("si el primer intento falla: reintenta una vez y persiste")
    void firstAttemptFails_retriesOnceAndSucceeds() {
        givenActiveTransaction();
        GameState state = mock(GameState.class);
        when(state.getTurnNumber()).thenReturn(TURN);
        when(matchStateService.getLiveState(MATCH_ID)).thenReturn(state);
        doThrow(new IllegalStateException("transient")).doNothing()
                .when(matchStateService).persistSnapshot(MATCH_ID, state);

        MatchContext.set(MATCH_ID);
        listener.onMatchEvent(new PrizeTakenEvent(Player.ONE, 3));

        verify(matchStateService, times(2)).persistSnapshot(MATCH_ID, state);
        verify(matchStateService).appendLog(eq(MATCH_ID), eq(TURN), eq("PRIZE_TAKEN"), any());
        // A recovered failure must not raise a durability alarm.
        verify(applicationEventPublisher, never()).publishEvent(any());
    }

    @Test
    @DisplayName("si falla tras el reintento: alerta con MatchPersistenceFailedEvent y no propaga")
    void persistenceFailsAfterRetry_alertsAndIsSwallowed() {
        givenActiveTransaction();
        GameState state = mock(GameState.class);
        when(state.getTurnNumber()).thenReturn(TURN);
        when(matchStateService.getLiveState(MATCH_ID)).thenReturn(state);
        doThrow(new IllegalStateException("db down"))
                .when(matchStateService).persistSnapshot(MATCH_ID, state);

        MatchContext.set(MATCH_ID);

        assertThatCode(() -> listener.onMatchEvent(new PrizeTakenEvent(Player.ONE, 3)))
                .doesNotThrowAnyException();
        verify(matchStateService, times(2)).persistSnapshot(MATCH_ID, state);
        verify(applicationEventPublisher).publishEvent(
                new MatchPersistenceFailedEvent(MATCH_ID, MatchEventType.PRIZE_TAKEN));
    }

    @Test
    @DisplayName("si el evento no serializa: degrada a payload type-only y persiste igual")
    void serializationFailure_logsTypeOnlyPayload() throws Exception {
        ObjectMapper failingMapper = mock(ObjectMapper.class);
        when(failingMapper.writeValueAsString(any()))
                .thenThrow(new com.fasterxml.jackson.core.JsonProcessingException("boom") {});
        MatchPersistenceListener withFailingMapper = new MatchPersistenceListener(
                publisher, matchStateService, new MatchEventMessageMapper(),
                failingMapper, applicationEventPublisher, transactionManager);
        givenActiveTransaction();
        GameState state = mock(GameState.class);
        when(state.getTurnNumber()).thenReturn(TURN);
        when(matchStateService.getLiveState(MATCH_ID)).thenReturn(state);

        MatchContext.set(MATCH_ID);
        withFailingMapper.onMatchEvent(new PrizeTakenEvent(Player.ONE, 3));

        ArgumentCaptor<String> payload = ArgumentCaptor.forClass(String.class);
        verify(matchStateService).appendLog(eq(MATCH_ID), eq(TURN), eq("PRIZE_TAKEN"), payload.capture());
        assertThat(payload.getValue()).contains("PRIZE_TAKEN");
    }

    @Test
    @DisplayName("si publicar la alerta falla: tampoco propaga (no rompe el Observer)")
    void alertPublishFailure_isSwallowed() {
        givenActiveTransaction();
        GameState state = mock(GameState.class);
        when(state.getTurnNumber()).thenReturn(TURN);
        when(matchStateService.getLiveState(MATCH_ID)).thenReturn(state);
        doThrow(new IllegalStateException("db down"))
                .when(matchStateService).persistSnapshot(MATCH_ID, state);
        doThrow(new RuntimeException("no subscriber"))
                .when(applicationEventPublisher).publishEvent(any());

        MatchContext.set(MATCH_ID);

        assertThatCode(() -> listener.onMatchEvent(new PrizeTakenEvent(Player.ONE, 3)))
                .doesNotThrowAnyException();
    }
}
