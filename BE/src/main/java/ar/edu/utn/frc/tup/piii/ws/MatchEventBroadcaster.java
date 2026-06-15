package ar.edu.utn.frc.tup.piii.ws;

import ar.edu.utn.frc.tup.piii.dtos.matches.ws.MatchEventMessage;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEvent;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEventListener;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEventPublisher;
import ar.edu.utn.frc.tup.piii.mappers.MatchEventMessageMapper;
import ar.edu.utn.frc.tup.piii.match.MatchContext;
import jakarta.annotation.PostConstruct;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

/**
 * WebSocket narrator of the engine's Observer (#218, RF-06). Registered as a
 * {@link MatchEventListener}, it pushes a public {@link MatchEventMessage} to
 * {@code /topic/match/{id}/events} for every event the engine publishes while
 * resolving an action (no private data — the board itself is never here).
 *
 * <p>It deliberately does <strong>not</strong> push board state: that travels
 * once per action via {@link ar.edu.utn.frc.tup.piii.services.MatchStateNotifier}
 * after the engine has fully applied the action, so clients never see a
 * half-resolved board (e.g. a 0-HP Active before its KO is resolved) and we
 * don't re-read state per event.</p>
 *
 * <h2>Match identity &amp; isolation</h2>
 * <p>{@code MatchEvent} carries no matchId; the orchestrator binds it via
 * {@link MatchContext} on the play thread, and this listener runs synchronously
 * inside {@code GameEngine.play(...)}. Narration is best-effort: any failure is
 * logged and swallowed so a transport hiccup can never break the engine's
 * publish loop (the persistence listener #221 runs on the same thread).</p>
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class MatchEventBroadcaster implements MatchEventListener {

    static final String EVENTS_DESTINATION = "/topic/match/%d/events";

    private final MatchEventPublisher publisher;
    private final SimpMessagingTemplate messagingTemplate;
    private final MatchEventMessageMapper eventMapper;

    @PostConstruct
    void register() {
        publisher.register(this);
    }

    @Override
    public void onMatchEvent(MatchEvent event) {
        Optional<Long> bound = MatchContext.current();
        if (bound.isEmpty()) {
            // Defensive: an event escaped a MatchContext window. Never break the
            // engine's publish loop for a transport concern.
            log.warn("MatchEvent {} published with no match bound to the thread; skipping narration.",
                    event.type());
            return;
        }
        long matchId = bound.get();
        try {
            MatchEventMessage message = eventMapper.toMessage(event);
            messagingTemplate.convertAndSend(String.format(EVENTS_DESTINATION, matchId), message);
        } catch (RuntimeException ex) {
            // RF-06: log + skip, never break the Observer chain (#221 persistence
            // and the engine action itself run on this same synchronous thread).
            log.warn("Failed to narrate event {} for match {}: {}",
                    event.type(), matchId, ex.getMessage());
        }
    }
}
