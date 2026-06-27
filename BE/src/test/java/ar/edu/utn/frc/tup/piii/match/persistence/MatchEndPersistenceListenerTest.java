package ar.edu.utn.frc.tup.piii.match.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import ar.edu.utn.frc.tup.piii.engine.event.MatchEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.event.MatchFinishedEvent;
import ar.edu.utn.frc.tup.piii.engine.event.PrizeTakenEvent;
import ar.edu.utn.frc.tup.piii.engine.event.SuddenDeathRoundStartEvent;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.victory.VictoryReason;
import ar.edu.utn.frc.tup.piii.entities.UserEntity;
import ar.edu.utn.frc.tup.piii.entities.match.MatchEndReason;
import ar.edu.utn.frc.tup.piii.entities.match.MatchEntity;
import ar.edu.utn.frc.tup.piii.entities.match.MatchPlayerEntity;
import ar.edu.utn.frc.tup.piii.entities.match.MatchStatus;
import ar.edu.utn.frc.tup.piii.entities.match.PlayerSlot;
import ar.edu.utn.frc.tup.piii.match.MatchContext;
import ar.edu.utn.frc.tup.piii.repositories.match.MatchPlayerRepository;
import ar.edu.utn.frc.tup.piii.repositories.match.MatchRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.SimpleTransactionStatus;

class MatchEndPersistenceListenerTest {

    private static final long MATCH_ID = 42L;

    private MatchEventPublisher publisher;
    private MatchRepository matchRepository;
    private MatchPlayerRepository matchPlayerRepository;
    private ApplicationEventPublisher applicationEventPublisher;
    private PlatformTransactionManager transactionManager;
    private MatchEndPersistenceListener listener;

    @BeforeEach
    void setUp() {
        publisher = mock(MatchEventPublisher.class);
        matchRepository = mock(MatchRepository.class);
        matchPlayerRepository = mock(MatchPlayerRepository.class);
        applicationEventPublisher = mock(ApplicationEventPublisher.class);
        transactionManager = mock(PlatformTransactionManager.class);
        listener = new MatchEndPersistenceListener(
                publisher, matchRepository, matchPlayerRepository,
                applicationEventPublisher, transactionManager);
    }

    @AfterEach
    void clearContext() {
        MatchContext.clear();
    }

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
    @DisplayName("evento no-MATCH_FINISHED es ignorado sin tocar repos")
    void onNonFinishedEvent_isIgnored() {
        givenActiveTransaction();
        MatchContext.set(MATCH_ID);

        listener.onMatchEvent(new PrizeTakenEvent(Player.ONE, 1));

        verifyNoInteractions(matchRepository, matchPlayerRepository, applicationEventPublisher);
    }

    @Test
    @DisplayName("sin match bindeado al thread: se loggea y skippea sin persistir")
    void withUnboundMatch_skipsPersist() {
        givenActiveTransaction();
        MatchContext.clear();

        listener.onMatchEvent(new MatchFinishedEvent(Player.ONE, VictoryReason.OPPONENT_NO_POKEMON));

        verifyNoInteractions(matchRepository, matchPlayerRepository);
    }

    @Test
    @DisplayName("MATCH_FINISHED por KO: status, winner, endReason=KNOCKOUT, finishedAt")
    void onFinished_byKnockout_persistsFullEndState() {
        givenActiveTransaction();
        MatchContext.set(MATCH_ID);
        MatchEntity match = new MatchEntity();
        match.setStatus(MatchStatus.ACTIVE);
        UserEntity user1 = userWithId(1L);
        UserEntity user2 = userWithId(2L);
        when(matchRepository.findById(MATCH_ID)).thenReturn(Optional.of(match));
        when(matchPlayerRepository.findByMatchId(MATCH_ID)).thenReturn(List.of(
                matchPlayer(user1, PlayerSlot.ONE),
                matchPlayer(user2, PlayerSlot.TWO)));

        listener.onMatchEvent(new MatchFinishedEvent(Player.ONE, VictoryReason.OPPONENT_NO_POKEMON));

        ArgumentCaptor<MatchEntity> saved = ArgumentCaptor.forClass(MatchEntity.class);
        verify(matchRepository).save(saved.capture());
        MatchEntity actual = saved.getValue();
        assertThat(actual.getStatus()).isEqualTo(MatchStatus.FINISHED);
        assertThat(actual.getEndReason()).isEqualTo(MatchEndReason.KNOCKOUT);
        assertThat(actual.getWinner()).isSameAs(user1);
        assertThat(actual.getFinishedAt()).isNotNull();
    }

    @ParameterizedTest(name = "{0} → {1}")
    @CsvSource({
            "PRIZES_DEPLETED, PRIZES",
            "OPPONENT_NO_POKEMON, KNOCKOUT",
            "DECK_OUT, DECK_OUT"
    })
    @DisplayName("VictoryReason → MatchEndReason por todos los reasons soportados")
    void reasonMapping_persistsExpectedEndReason(VictoryReason reason, MatchEndReason expected) {
        givenActiveTransaction();
        MatchContext.set(MATCH_ID);
        MatchEntity match = new MatchEntity();
        match.setStatus(MatchStatus.ACTIVE);
        UserEntity user1 = userWithId(1L);
        when(matchRepository.findById(MATCH_ID)).thenReturn(Optional.of(match));
        when(matchPlayerRepository.findByMatchId(MATCH_ID)).thenReturn(List.of(
                matchPlayer(user1, PlayerSlot.ONE)));

        listener.onMatchEvent(new MatchFinishedEvent(Player.ONE, reason));

        ArgumentCaptor<MatchEntity> saved = ArgumentCaptor.forClass(MatchEntity.class);
        verify(matchRepository).save(saved.capture());
        assertThat(saved.getValue().getEndReason()).isEqualTo(expected);
    }

    @Test
    @DisplayName("Ganador definitivo tras rounds de muerte súbita → endReason=SUDDEN_DEATH aunque el evento traiga PRIZES_DEPLETED")
    void onFinished_afterSuddenDeathRounds_persistsSuddenDeathEndReason() {
        givenActiveTransaction();
        MatchContext.set(MATCH_ID);
        MatchEntity match = new MatchEntity();
        match.setStatus(MatchStatus.ACTIVE);
        match.setSuddenDeathRounds(1);
        when(matchRepository.findById(MATCH_ID)).thenReturn(Optional.of(match));

        listener.onMatchEvent(new MatchFinishedEvent(Player.ONE, VictoryReason.PRIZES_DEPLETED));

        ArgumentCaptor<MatchEntity> saved = ArgumentCaptor.forClass(MatchEntity.class);
        verify(matchRepository).save(saved.capture());
        assertThat(saved.getValue().getStatus()).isEqualTo(MatchStatus.FINISHED);
        assertThat(saved.getValue().getEndReason()).isEqualTo(MatchEndReason.SUDDEN_DEATH);
    }

    @Test
    @DisplayName("SuddenDeathRoundStartEvent: incrementa suddenDeathRounds, status queda ACTIVE")
    void onSuddenDeathRoundStart_incrementsSuddenDeathRoundsAndKeepsActiveStatus() {
        givenActiveTransaction();
        MatchContext.set(MATCH_ID);
        MatchEntity match = new MatchEntity();
        match.setStatus(MatchStatus.ACTIVE);
        match.setSuddenDeathRounds(1);
        when(matchRepository.findById(MATCH_ID)).thenReturn(Optional.of(match));

        listener.onMatchEvent(new SuddenDeathRoundStartEvent(2));

        ArgumentCaptor<MatchEntity> saved = ArgumentCaptor.forClass(MatchEntity.class);
        verify(matchRepository).save(saved.capture());
        MatchEntity actual = saved.getValue();
        assertThat(actual.getSuddenDeathRounds()).isEqualTo(2);
        assertThat(actual.getStatus()).isEqualTo(MatchStatus.ACTIVE);
        assertThat(actual.getEndReason()).isNull();
        assertThat(actual.getFinishedAt()).isNull();
    }

    @Test
    @DisplayName("match ya FINISHED (ej. surrender previo): idempotente, no sobreescribe")
    void onAlreadyFinishedMatch_isIdempotent() {
        givenActiveTransaction();
        MatchContext.set(MATCH_ID);
        MatchEntity match = new MatchEntity();
        match.setStatus(MatchStatus.FINISHED);
        match.setEndReason(MatchEndReason.SURRENDER);
        when(matchRepository.findById(MATCH_ID)).thenReturn(Optional.of(match));

        listener.onMatchEvent(new MatchFinishedEvent(Player.ONE, VictoryReason.OPPONENT_NO_POKEMON));

        verify(matchRepository, never()).save(any());
        assertThat(match.getEndReason()).isEqualTo(MatchEndReason.SURRENDER);
    }

    @Test
    @DisplayName("falla transitoria: retry una vez; si falla de nuevo, alerta y no rompe el publish loop")
    void onTransientFailure_retriesOnceAndAlerts() {
        givenActiveTransaction();
        MatchContext.set(MATCH_ID);
        doThrow(new RuntimeException("db down"))
                .when(matchRepository).findById(MATCH_ID);

        listener.onMatchEvent(new MatchFinishedEvent(Player.ONE, VictoryReason.OPPONENT_NO_POKEMON));

        verify(matchRepository, times(2)).findById(MATCH_ID);
        ArgumentCaptor<MatchPersistenceFailedEvent> alert =
                ArgumentCaptor.forClass(MatchPersistenceFailedEvent.class);
        verify(applicationEventPublisher).publishEvent(alert.capture());
        assertThat(alert.getValue().matchId()).isEqualTo(MATCH_ID);
    }

    private static UserEntity userWithId(long id) {
        UserEntity user = new UserEntity();
        user.setId(id);
        return user;
    }

    private static MatchPlayerEntity matchPlayer(UserEntity user, PlayerSlot slot) {
        MatchPlayerEntity entity = new MatchPlayerEntity();
        entity.setUser(user);
        entity.setSlot(slot);
        return entity;
    }
}
