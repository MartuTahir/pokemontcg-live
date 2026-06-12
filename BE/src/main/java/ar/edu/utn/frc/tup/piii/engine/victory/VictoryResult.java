package ar.edu.utn.frc.tup.piii.engine.victory;

import ar.edu.utn.frc.tup.piii.engine.model.state.Player;

/**
 * Outcome of a victory check (RF-01f).
 *
 * @param winner the winning player; {@code null} when {@code reason} is
 *               {@link VictoryReason#SUDDEN_DEATH} (no winner yet, a tie-break
 *               match begins)
 * @param reason why the match ended
 */
public record VictoryResult(Player winner, VictoryReason reason) {
}
