package ar.edu.utn.frc.tup.piii.engine.victory;

import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import java.util.Optional;

/**
 * Checks the three victory conditions plus sudden death after each relevant
 * action (RF-01f).
 *
 * <p>Coverage target ≥ 80% (architecture.md).</p>
 */
@FunctionalInterface
public interface VictoryConditionChecker {

    /**
     * Evaluates the current state for an end-of-match condition.
     *
     * @param state current match state
     * @return the {@link VictoryResult} if the match has ended (or a tie-break
     *         must start), otherwise {@link Optional#empty()}
     */
    Optional<VictoryResult> check(GameState state);
}
