package ar.edu.utn.frc.tup.piii.engine.status;

/**
 * Single coin flip, the only source of randomness RF-01e needs (QUEMADO and
 * DORMIDO resolve on a coin flip between turns).
 *
 * <p>Abstracted behind an interface so the engine stays deterministic under
 * test: production wires a {@link RandomCoinFlipper}, while tests inject a
 * scripted double that returns a fixed heads/tails sequence (RNF-04, the flip
 * must be injectable/mockeable).</p>
 */
@FunctionalInterface
public interface CoinFlipper {

    /**
     * Flips a fair coin.
     *
     * @return {@code true} for heads (cara), {@code false} for tails (cruz)
     */
    boolean flip();

    /**
     * Flips the coin {@code times} times and returns the head/tail counts (#468).
     * Used by the DMG_TIMES_X family (damage scales with heads) and the
     * FLIP_PER_X family (inner effect runs per heads or per tails). The default
     * implementation reuses {@link #flip()} so every existing {@link CoinFlipper}
     * — production and test doubles — gets {@code flipN} for free.
     *
     * @param times how many flips to perform; must be ≥ 0
     * @return the aggregated outcome of the sequence
     * @throws IllegalArgumentException when {@code times} is negative
     */
    default FlipNResult flipN(int times) {
        if (times < 0) {
            throw new IllegalArgumentException("times must be non-negative, got: " + times);
        }
        int heads = 0;
        for (int i = 0; i < times; i++) {
            if (flip()) {
                heads++;
            }
        }
        return new FlipNResult(heads, times - heads);
    }
}
