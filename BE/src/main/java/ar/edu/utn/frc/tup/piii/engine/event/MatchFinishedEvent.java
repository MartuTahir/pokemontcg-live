package ar.edu.utn.frc.tup.piii.engine.event;

import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.victory.VictoryReason;

/**
 * The match transitioned to {@code MatchState.FINISHED} by rules (#452 — RF-01f).
 * Carries the winner and the reason so the durability arm can persist
 * {@code MatchEntity.status / winner / endReason / finishedAt} and the WebSocket
 * narrator can announce the closing entry.
 *
 * <p>{@code winner} is {@code null} when {@code reason} is
 * {@link VictoryReason#SUDDEN_DEATH} — a tie-break match begins and the winner
 * is not yet known.</p>
 *
 * <p>Surrender is NOT emitted as this event; that path persists the entity
 * directly from {@code MatchStateServiceImpl.surrender} and does not flow through
 * the engine.</p>
 */
public record MatchFinishedEvent(Player winner, VictoryReason reason) implements MatchEvent {

    @Override
    public MatchEventType type() {
        return MatchEventType.MATCH_FINISHED;
    }
}
