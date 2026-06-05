package ar.edu.utn.frc.tup.piii.engine.status;

import java.util.Random;

/**
 * Production {@link CoinFlipper} backed by {@link Random}. A seed-bearing
 * constructor is exposed so a match can be made reproducible end-to-end if
 * needed, without coupling the engine to any particular RNG configuration.
 */
public class RandomCoinFlipper implements CoinFlipper {

    private final Random random;

    /** Creates a flipper seeded from the default {@link Random} source. */
    public RandomCoinFlipper() {
        this(new Random());
    }

    /**
     * Creates a flipper over a caller-provided {@link Random}, allowing a fixed
     * seed for reproducible matches.
     *
     * @param random the randomness source backing each flip
     */
    public RandomCoinFlipper(Random random) {
        this.random = random;
    }

    @Override
    public boolean flip() {
        return random.nextBoolean();
    }
}
