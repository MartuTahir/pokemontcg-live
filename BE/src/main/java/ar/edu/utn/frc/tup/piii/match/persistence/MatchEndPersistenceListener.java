package ar.edu.utn.frc.tup.piii.match.persistence;

import ar.edu.utn.frc.tup.piii.engine.event.MatchEvent;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEventListener;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.event.MatchFinishedEvent;
import ar.edu.utn.frc.tup.piii.engine.event.SuddenDeathRoundStartEvent;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.victory.VictoryReason;
import ar.edu.utn.frc.tup.piii.entities.match.MatchEndReason;
import ar.edu.utn.frc.tup.piii.entities.match.MatchEntity;
import ar.edu.utn.frc.tup.piii.entities.match.MatchPlayerEntity;
import ar.edu.utn.frc.tup.piii.entities.match.MatchStatus;
import ar.edu.utn.frc.tup.piii.entities.match.PlayerSlot;
import ar.edu.utn.frc.tup.piii.match.MatchContext;
import ar.edu.utn.frc.tup.piii.repositories.match.MatchPlayerRepository;
import ar.edu.utn.frc.tup.piii.repositories.match.MatchRepository;
import jakarta.annotation.PostConstruct;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Durability arm for {@link MatchFinishedEvent} (#452, RF-01f): when the engine
 * declares a rule-based end of match, this listener flips the {@code MatchEntity}
 * to {@link MatchStatus#FINISHED}, sets the winner user, maps {@link VictoryReason}
 * to the persisted {@link MatchEndReason}, and stamps {@code finishedAt}.
 *
 * <p>Lives next to {@link MatchPersistenceListener} (#221) — that one persists
 * snapshots and the append-only log for every event; this one is the closing
 * write that updates the row participants and lobbies read. Surrender keeps
 * its own path in {@code MatchStateServiceImpl.surrender} since it never flows
 * through the engine.</p>
 *
 * <p>Same resilience pattern: thread-local {@link MatchContext} binds the
 * matchId, the entity write runs in a {@link TransactionTemplate} unit, and a
 * failure is logged and swallowed so it can never break the engine publish loop
 * nor corrupt the in-memory state.</p>
 */
@Component
@Slf4j
public class MatchEndPersistenceListener implements MatchEventListener {

    private final MatchEventPublisher publisher;
    private final MatchRepository matchRepository;
    private final MatchPlayerRepository matchPlayerRepository;
    private final ApplicationEventPublisher applicationEventPublisher;
    private final TransactionTemplate transactionTemplate;

    public MatchEndPersistenceListener(
            MatchEventPublisher publisher,
            MatchRepository matchRepository,
            MatchPlayerRepository matchPlayerRepository,
            ApplicationEventPublisher applicationEventPublisher,
            PlatformTransactionManager transactionManager) {
        this.publisher = publisher;
        this.matchRepository = matchRepository;
        this.matchPlayerRepository = matchPlayerRepository;
        this.applicationEventPublisher = applicationEventPublisher;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    @PostConstruct
    void register() {
        publisher.register(this);
    }

    @Override
    public void onMatchEvent(MatchEvent event) {
        if (event instanceof MatchFinishedEvent finished) {
            handleMatchFinished(finished);
        } else if (event instanceof SuddenDeathRoundStartEvent suddenDeath) {
            handleSuddenDeathRoundStart(suddenDeath);
        }
    }

    private void handleMatchFinished(MatchFinishedEvent finished) {
        Optional<Long> bound = MatchContext.current();
        if (bound.isEmpty()) {
            log.warn("MATCH_FINISHED published with no match bound to the thread; skipping persistence.");
            return;
        }
        long matchId = bound.get();
        if (tryPersist(matchId, finished)) {
            return;
        }
        log.warn("Retrying persistence of MATCH_FINISHED for match {} after a failure.", matchId);
        if (tryPersist(matchId, finished)) {
            return;
        }
        log.error("Persistence of MATCH_FINISHED for match {} failed after a retry; giving up.", matchId);
        alertPersistenceFailure(matchId, finished);
    }

    private void handleSuddenDeathRoundStart(SuddenDeathRoundStartEvent event) {
        Optional<Long> bound = MatchContext.current();
        if (bound.isEmpty()) {
            log.warn("SUDDEN_DEATH_ROUND_START published with no match bound to the thread; skipping persistence.");
            return;
        }
        long matchId = bound.get();
        if (tryPersistSuddenDeath(matchId)) {
            return;
        }
        log.warn("Retrying persistence of SUDDEN_DEATH_ROUND_START for match {} after a failure.", matchId);
        if (tryPersistSuddenDeath(matchId)) {
            return;
        }
        log.error("Persistence of SUDDEN_DEATH_ROUND_START for match {} failed after a retry; giving up.", matchId);
        alertPersistenceFailure(matchId, event);
    }

    private boolean tryPersistSuddenDeath(long matchId) {
        try {
            transactionTemplate.executeWithoutResult(status -> persistSuddenDeath(matchId));
            return true;
        } catch (RuntimeException ex) {
            log.warn("Failed to persist SUDDEN_DEATH_ROUND_START for match {}: {}", matchId, ex.getMessage());
            return false;
        }
    }

    private void persistSuddenDeath(long matchId) {
        MatchEntity match = matchRepository.findById(matchId).orElse(null);
        if (match == null) {
            log.warn("SUDDEN_DEATH_ROUND_START arrived for match {} but no entity exists; skipping.", matchId);
            return;
        }
        match.setSuddenDeathRounds(match.getSuddenDeathRounds() + 1);
        matchRepository.save(match);
    }

    private boolean tryPersist(long matchId, MatchFinishedEvent event) {
        try {
            transactionTemplate.executeWithoutResult(status -> persist(matchId, event));
            return true;
        } catch (RuntimeException ex) {
            log.warn("Failed to persist MATCH_FINISHED for match {}: {}", matchId, ex.getMessage());
            return false;
        }
    }

    private void persist(long matchId, MatchFinishedEvent event) {
        MatchEntity match = matchRepository.findById(matchId).orElse(null);
        if (match == null) {
            log.warn("MATCH_FINISHED arrived for match {} but no entity exists; skipping.", matchId);
            return;
        }
        if (match.getStatus() == MatchStatus.FINISHED) {
            // Idempotent: a surrender or a previous attempt may have already closed
            // this row. Do not clobber the existing winner/endReason.
            return;
        }
        match.setStatus(MatchStatus.FINISHED);
        // If the match went through any sudden-death round, the final endReason is
        // SUDDEN_DEATH regardless of which specific condition the winner triggered.
        MatchEndReason endReason = match.getSuddenDeathRounds() > 0
                ? MatchEndReason.SUDDEN_DEATH
                : toEndReason(event.reason());
        match.setEndReason(endReason);
        match.setFinishedAt(LocalDateTime.now());
        match.setWinner(resolveWinnerUser(matchId, event.winner()));
        matchRepository.save(match);
    }

    private static MatchEndReason toEndReason(VictoryReason reason) {
        if (reason == null) {
            return null;
        }
        return switch (reason) {
            case PRIZES_DEPLETED -> MatchEndReason.PRIZES;
            case OPPONENT_NO_POKEMON -> MatchEndReason.KNOCKOUT;
            case DECK_OUT -> MatchEndReason.DECK_OUT;
            // SUDDEN_DEATH is intercepted by DefaultGameEngine before MatchFinishedEvent
            // is published; it never reaches this mapper. Handled via suddenDeathRounds > 0
            // check in persist() instead.
            case SUDDEN_DEATH -> null;
        };
    }

    private ar.edu.utn.frc.tup.piii.entities.UserEntity resolveWinnerUser(long matchId, Player winner) {
        if (winner == null) {
            return null;
        }
        PlayerSlot targetSlot = winner == Player.ONE ? PlayerSlot.ONE : PlayerSlot.TWO;
        List<MatchPlayerEntity> players = matchPlayerRepository.findByMatchId(matchId);
        return players.stream()
                .filter(p -> p.getSlot() == targetSlot)
                .map(MatchPlayerEntity::getUser)
                .findFirst()
                .orElse(null);
    }

    private void alertPersistenceFailure(long matchId, MatchEvent event) {
        try {
            applicationEventPublisher.publishEvent(
                    new MatchPersistenceFailedEvent(matchId, event.type()));
        } catch (RuntimeException ex) {
            log.warn("Failed to publish persistence-failure alert for match {}: {}",
                    matchId, ex.getMessage());
        }
    }
}
