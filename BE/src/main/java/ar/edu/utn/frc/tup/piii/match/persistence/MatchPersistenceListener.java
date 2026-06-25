package ar.edu.utn.frc.tup.piii.match.persistence;

import ar.edu.utn.frc.tup.piii.engine.event.MatchEvent;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEventListener;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.mappers.MatchEventMessageMapper;
import ar.edu.utn.frc.tup.piii.match.MatchContext;
import ar.edu.utn.frc.tup.piii.services.MatchStateService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import java.util.Optional;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Durability arm of the engine's Observer (#221, RF-05): registered as a
 * {@link MatchEventListener} next to the WebSocket narrator (#218
 * {@code MatchEventBroadcaster}), it persists the match's progress on every
 * event the engine publishes while resolving an action — it refreshes the
 * {@code MatchSnapshot} and appends an entry to the append-only {@code MatchLog}.
 *
 * <h2>Threading &amp; identity</h2>
 * <p>{@code MatchEvent} carries no matchId; the orchestrator binds it via
 * {@link MatchContext} on the play thread and this listener runs synchronously
 * inside {@code GameEngine.play(...)}. The snapshot and the log entry are written
 * in a single {@link TransactionTemplate} unit (atomic together), separate from
 * the broadcast which is its own listener — the broadcast never waits on this
 * DB write. A {@code TransactionTemplate} is used rather than {@code @Transactional}
 * because the publisher registers the raw bean ({@code register(this)}), so a
 * method-level transactional proxy would be bypassed.</p>
 *
 * <h2>Resilience</h2>
 * <p>Persistence is best-effort with respect to the engine: a failure is logged
 * and swallowed so it can never break the engine's publish loop nor corrupt the
 * in-memory state the engine already mutated. Retry and error-event alerting are
 * layered on top in follow-up slices.</p>
 */
@Component
@Slf4j
public class MatchPersistenceListener implements MatchEventListener {

    private final MatchEventPublisher publisher;
    private final MatchStateService matchStateService;
    private final MatchEventMessageMapper eventMapper;
    private final ObjectMapper objectMapper;
    private final ApplicationEventPublisher applicationEventPublisher;
    private final TransactionTemplate transactionTemplate;

    public MatchPersistenceListener(
            MatchEventPublisher publisher,
            MatchStateService matchStateService,
            MatchEventMessageMapper eventMapper,
            ObjectMapper objectMapper,
            ApplicationEventPublisher applicationEventPublisher,
            PlatformTransactionManager transactionManager) {
        this.publisher = publisher;
        this.matchStateService = matchStateService;
        this.eventMapper = eventMapper;
        this.objectMapper = objectMapper;
        this.applicationEventPublisher = applicationEventPublisher;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    @PostConstruct
    void register() {
        publisher.register(this);
    }

    @Override
    public void onMatchEvent(MatchEvent event) {
        Optional<Long> bound = MatchContext.current();
        if (bound.isEmpty()) {
            // Defensive: an event escaped a MatchContext window. Never break the
            // engine's publish loop for a persistence concern.
            log.warn("MatchEvent {} published with no match bound to the thread; skipping persistence.",
                    event.type());
            return;
        }
        long matchId = bound.get();
        if (tryPersist(matchId, event)) {
            return;
        }
        // A persist runs in one transaction, so a failed attempt rolled back fully
        // (no partial snapshot/log): retrying once re-reads the live state and
        // re-derives the seq counters cleanly. A transient DB hiccup recovers here.
        log.warn("Retrying persistence of event {} for match {} after a failure.",
                event.type(), matchId);
        if (tryPersist(matchId, event)) {
            return;
        }
        // Both attempts failed. Swallow so the engine's publish loop is never broken
        // and the already-applied in-memory state stays intact (the broadcast #218
        // and the action itself run on this same thread), then alert out-of-band.
        log.error("Persistence of event {} for match {} failed after a retry; giving up.",
                event.type(), matchId);
        alertPersistenceFailure(matchId, event);
    }

    /**
     * Emits a {@link MatchPersistenceFailedEvent} so monitoring can react to lost
     * durability. Guarded: a misbehaving alert listener must not, in turn, break
     * the engine's publish loop.
     */
    private void alertPersistenceFailure(long matchId, MatchEvent event) {
        try {
            applicationEventPublisher.publishEvent(
                    new MatchPersistenceFailedEvent(matchId, event.type()));
        } catch (RuntimeException ex) {
            log.warn("Failed to publish persistence-failure alert for match {}: {}",
                    matchId, ex.getMessage());
        }
    }

    /** Persists once; returns {@code true} on success, {@code false} if it threw. */
    private boolean tryPersist(long matchId, MatchEvent event) {
        try {
            persist(matchId, event);
            return true;
        } catch (RuntimeException ex) {
            log.warn("Failed to persist event {} for match {}: {}",
                    event.type(), matchId, ex.getMessage());
            return false;
        }
    }

    private void persist(long matchId, MatchEvent event) {
        GameState state = matchStateService.getLiveState(matchId);
        if (state == null) {
            // No in-engine state yet (e.g. an event before the first turn). Nothing
            // to snapshot; the action flow guards against this, so just skip.
            log.warn("Match {} has no live state on event {}; skipping persistence.",
                    matchId, event.type());
            return;
        }
        String payload = serialize(event);
        transactionTemplate.executeWithoutResult(status -> {
            matchStateService.persistSnapshot(matchId, state);
            matchStateService.appendLog(matchId, state.getTurnNumber(), event.type().name(), payload);
        });
    }

    /**
     * Serializes the event's public narration as the log payload. Degrades to a
     * type-only document so a serialization quirk never loses the log entry.
     */
    private String serialize(MatchEvent event) {
        try {
            return objectMapper.writeValueAsString(eventMapper.toMessage(event));
        } catch (JsonProcessingException ex) {
            log.warn("Could not serialize event {}; logging type only: {}", event.type(), ex.getMessage());
            return "{\"type\":\"" + event.type().name() + "\"}";
        }
    }
}
