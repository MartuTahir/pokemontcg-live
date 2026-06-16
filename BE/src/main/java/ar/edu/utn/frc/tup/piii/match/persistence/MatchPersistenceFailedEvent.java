package ar.edu.utn.frc.tup.piii.match.persistence;

import ar.edu.utn.frc.tup.piii.engine.event.MatchEventType;

/**
 * Spring application event published by {@link MatchPersistenceListener} (#221)
 * when a match event cannot be durably stored even after a retry. It lets an
 * out-of-band alerting / monitoring listener react without the engine ever
 * knowing: the in-memory state is untouched and the action already succeeded —
 * only durability degraded.
 *
 * <p>A Spring {@code ApplicationEvent} is used deliberately rather than an engine
 * {@code MatchEvent}: routing the alarm back through the engine's Observer would
 * loop through this same persistence listener and the WebSocket broadcaster,
 * conflating a durability alert with gameplay narration.</p>
 *
 * @param matchId   the match whose event could not be persisted
 * @param eventType the kind of engine event that failed to persist
 */
public record MatchPersistenceFailedEvent(long matchId, MatchEventType eventType) {
}
