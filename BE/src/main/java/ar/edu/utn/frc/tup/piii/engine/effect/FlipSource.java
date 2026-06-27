package ar.edu.utn.frc.tup.piii.engine.effect;

import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.status.CoinFlipper;

/**
 * Strategy that produces the number of heads counted from a flip sequence (#468).
 * Used by {@link DamageTimesHeadsEffect} to compute the multiplier for attacks
 * whose damage scales with heads — the three cases differ in how many flips
 * happen, not in what is done with the heads.
 *
 * <p>Sealed so the family stays a closed, exhaustively-known set: a new XY1
 * attack pattern means a new permitted case here, never an open-ended hierarchy.
 * The strategy receives the {@link CoinFlipper} so randomness stays injectable
 * (RNF-04) and tests can script the sequence deterministically.</p>
 */
public sealed interface FlipSource {

    /**
     * @param coin the injected coin flipper (production: random; tests: scripted)
     * @param ctx  the current attack context, available to state-driven sources
     * @return how many heads the source produced
     */
    int countHeads(CoinFlipper coin, AttackContext ctx);

    /**
     * Flip a fixed number of coins regardless of state (e.g. Chespin "Pin
     * Missile" with 4, Cloyster "Spike Cannon" with 5).
     */
    record FixedFlips(int flips) implements FlipSource {
        public FixedFlips {
            if (flips <= 0) {
                throw new IllegalArgumentException("flips must be positive, got: " + flips);
            }
        }

        @Override
        public int countHeads(CoinFlipper coin, AttackContext ctx) {
            return coin.flipN(flips).heads();
        }
    }

    /**
     * Flip a coin until tails comes up; the heads count is the streak length
     * (e.g. Whirlipede "Continuous Tumble").
     */
    record FlipUntilTails() implements FlipSource {
        @Override
        public int countHeads(CoinFlipper coin, AttackContext ctx) {
            int heads = 0;
            while (coin.flip()) {
                heads++;
            }
            return heads;
        }
    }

    /**
     * Flip one coin for each unit counted by a {@link DamageCondition} read
     * against the current context (e.g. Rhyperior "Rock Black": one flip per
     * Fighting Energy attached; Tauros "Seething Anger": one flip per own damage
     * counter). Reuses the #466 condition catalogue as the state-counting
     * mechanism — no duplicated counting logic.
     */
    record FlipPerCondition(DamageCondition source) implements FlipSource {
        public FlipPerCondition {
            if (source == null) {
                throw new IllegalArgumentException("source must not be null");
            }
        }

        @Override
        public int countHeads(CoinFlipper coin, AttackContext ctx) {
            return coin.flipN(source.unitsIn(ctx)).heads();
        }
    }
}
