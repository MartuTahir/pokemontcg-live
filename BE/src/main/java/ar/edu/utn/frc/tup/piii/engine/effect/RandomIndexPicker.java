package ar.edu.utn.frc.tup.piii.engine.effect;

import java.util.Random;

/**
 * Production {@link RandomPicker} backed by {@link java.util.Random#nextInt(int)}.
 * Mirrors the design of {@link RandomDeckShuffler}: one default constructor for
 * ordinary use and one seed-bearing constructor to reproduce results end-to-end.
 */
public final class RandomIndexPicker implements RandomPicker {

    private final Random random;

    /** Creates a picker seeded from the default {@link Random} source. */
    public RandomIndexPicker() {
        this(new Random());
    }

    /**
     * Creates a picker over a caller-provided {@link Random}, allowing a fixed
     * seed for reproducible matches.
     *
     * @param random the randomness source backing each pick
     */
    public RandomIndexPicker(Random random) {
        this.random = random;
    }

    @Override
    public int pickIndex(int bound) {
        return random.nextInt(bound);
    }
}
