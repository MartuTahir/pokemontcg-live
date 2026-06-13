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
}
