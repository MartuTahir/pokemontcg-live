package ar.edu.utn.frc.tup.piii.engine.effect;

/**
 * Picks a random index in the range {@code [0, bound)}, decoupling randomness
 * from effects that need to target a random element in a collection (e.g.
 * {@link ShuffleRandomFromHandEffect}).
 *
 * <p>Production wires {@link RandomIndexPicker}. Tests inject a deterministic
 * lambda (e.g. {@code bound -> 0}) to make assertions exact, keeping the engine
 * compliant with RNF-04 (randomness must be injectable/mockeable).</p>
 */
@FunctionalInterface
public interface RandomPicker {

    /**
     * Returns a random index in {@code [0, bound)}.
     *
     * @param bound the exclusive upper bound; must be positive
     * @return a non-negative integer strictly less than {@code bound}
     */
    int pickIndex(int bound);
}
