package ar.edu.utn.frc.tup.piii.engine.effect;

import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.event.CoinFlipForEffectEvent;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.status.CoinFlipper;
import ar.edu.utn.frc.tup.piii.engine.status.FlipNResult;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * FLIP_PER_X family (#468): decorator that flips {@code flips} coins and runs
 * the {@code inner} strategy once per result of the configured {@link Side} —
 * heads for Lapras "Seafaring" ("for each heads, attach a Water Energy"), tails
 * for Malamar "Mental Trash" ("for each tails, opponent discards"). The inner
 * effect is invoked through its {@code applyPostDamage} hook (RF-01c step 7),
 * which is where these XY1 attacks all live.
 *
 * <p>Wrapping the inner effect lets each XY1 case reuse existing leaves verbatim
 * ({@code AttachEnergyEffect}, {@code RandomHandDiscardEffect}, ...) without
 * baking the "N coins" logic into every one. This is the multi-applicator twin
 * of {@link IfHeadsEffect}, which gates a single application behind one coin.</p>
 */
public final class FlipNPerEffectEffect implements AttackEffectStrategy {

    /** Which coin face triggers an inner application — XY1 has both. */
    public enum Side { HEADS, TAILS }

    private final CoinFlipper coin;
    private final int flips;
    private final AttackEffectStrategy inner;
    private final Side side;
    private final MatchEventPublisher events;

    public FlipNPerEffectEffect(CoinFlipper coin, int flips, AttackEffectStrategy inner, Side side) {
        this(coin, flips, inner, side, null);
    }

    public FlipNPerEffectEffect(CoinFlipper coin, int flips, AttackEffectStrategy inner, Side side, MatchEventPublisher events) {
        if (coin == null) {
            throw new IllegalArgumentException("coin must not be null");
        }
        if (flips <= 0) {
            throw new IllegalArgumentException("flips must be positive, got: " + flips);
        }
        if (inner == null) {
            throw new IllegalArgumentException("inner must not be null");
        }
        if (side == null) {
            throw new IllegalArgumentException("side must not be null");
        }
        this.coin = coin;
        this.flips = flips;
        this.inner = inner;
        this.side = side;
        this.events = events;
    }

    @Override
    public void applyPostDamage(AttackContext ctx) {
        FlipNResult result = coin.flipN(flips);
        if (events != null) {
            List<String> flipResults = new ArrayList<>(flips);
            flipResults.addAll(Collections.nCopies(result.heads(), "HEADS"));
            flipResults.addAll(Collections.nCopies(result.tails(), "TAILS"));
            events.publish(new CoinFlipForEffectEvent(ctx.getAttackerOwner(), ctx.getAttack().getName(),
                    List.copyOf(flipResults),
                    side == Side.HEADS ? result.heads() : result.tails()));
        }
        int triggers = (side == Side.HEADS) ? result.heads() : result.tails();
        for (int i = 0; i < triggers; i++) {
            inner.applyPostDamage(ctx);
        }
    }
}
