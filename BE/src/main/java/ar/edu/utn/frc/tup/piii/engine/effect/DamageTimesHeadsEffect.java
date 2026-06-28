package ar.edu.utn.frc.tup.piii.engine.effect;

import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.event.CoinFlipForEffectEvent;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.status.CoinFlipper;
import java.util.List;

/**
 * DMG_TIMES_X family (#468): attacks whose base damage is "{@code damagePerHead}
 * damage times the number of heads", regardless of how those heads were obtained.
 * The variable part — how many flips happen, and whether the count comes from
 * state or a hardcoded number — is delegated to a {@link FlipSource}, so the
 * leaf composes with all three XY1 variants (fixed, until-tails, per-state).
 *
 * <p>Hooks into {@code applyDamageModifier} (RF-01c step 5.5, installed by #466)
 * and accumulates into {@link AttackContext#setExtraBaseDamage(int)}, which
 * {@code CalculateDamageHandler} folds into the printed base before the x2
 * Weakness multiply. The catalog entry for these attacks has {@code baseDamage}
 * empty: the whole damage is the contribution of this strategy. Never writes
 * {@code ctx.damage} — that math belongs to step 6 exclusively.</p>
 */
public final class DamageTimesHeadsEffect implements AttackEffectStrategy {

    private static final int HP_PER_COUNTER = 10;

    private final CoinFlipper coin;
    private final FlipSource source;
    private final int damagePerHead;
    private final MatchEventPublisher events;

    public DamageTimesHeadsEffect(CoinFlipper coin, FlipSource source, int damagePerHead) {
        this(coin, source, damagePerHead, null);
    }

    public DamageTimesHeadsEffect(CoinFlipper coin, FlipSource source, int damagePerHead, MatchEventPublisher events) {
        if (coin == null) {
            throw new IllegalArgumentException("coin must not be null");
        }
        if (source == null) {
            throw new IllegalArgumentException("source must not be null");
        }
        if (damagePerHead <= 0 || damagePerHead % HP_PER_COUNTER != 0) {
            throw new IllegalArgumentException(
                    "damagePerHead must be a positive multiple of 10, got: " + damagePerHead);
        }
        this.coin = coin;
        this.source = source;
        this.damagePerHead = damagePerHead;
        this.events = events;
    }

    @Override
    public void applyDamageModifier(AttackContext ctx) {
        int heads = source.countHeads(coin, ctx);
        if (events != null) {
            events.publish(new CoinFlipForEffectEvent(ctx.getAttackerOwner(), ctx.getAttack().getName(),
                    List.of(), heads));
        }
        if (heads > 0) {
            ctx.setExtraBaseDamage(ctx.getExtraBaseDamage() + heads * damagePerHead);
        }
    }
}
