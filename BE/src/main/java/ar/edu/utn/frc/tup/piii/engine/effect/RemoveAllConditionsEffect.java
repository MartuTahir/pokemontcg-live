package ar.edu.utn.frc.tup.piii.engine.effect;

import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.status.StatusEffectManager;
import java.util.List;

/**
 * Post-damage strategy (RF-01c step 7) that removes every active special
 * condition from one or both Active Pokémon, depending on the {@link Target}.
 * Covers the "remove all Special Conditions" text of XY1 attacks — Corsola's
 * "Refresh" (xy1-36) being the canonical case: after healing 30 HP on itself
 * it also cures any conditions it might carry.
 *
 * <p>Resolution mirrors {@link ApplyConditionEffect}: ATTACKER maps to the
 * attacking Active, DEFENDER maps to the defending Active, and BOTH_ACTIVE
 * clears both. Targets outside that domain throw
 * {@link IllegalArgumentException}.</p>
 *
 * <p>Clearing is delegated entirely to {@link StatusEffectManager#clear(CardInPlay)},
 * so RF-01e semantics (which conditions are removable vs. persistent) remain
 * encapsulated in the manager.</p>
 */
public final class RemoveAllConditionsEffect implements AttackEffectStrategy {

    private final StatusEffectManager statusEffects;
    private final Target target;

    public RemoveAllConditionsEffect(StatusEffectManager statusEffects, Target target) {
        this.statusEffects = statusEffects;
        this.target = target;
    }

    @Override
    public void applyPostDamage(AttackContext ctx) {
        for (CardInPlay card : resolve(target, ctx)) {
            statusEffects.clear(card);
        }
    }

    private static List<CardInPlay> resolve(Target target, AttackContext ctx) {
        return switch (target) {
            case ATTACKER -> List.of(ctx.getAttacker());
            case DEFENDER -> List.of(ctx.getDefender());
            case BOTH_ACTIVE -> List.of(ctx.getAttacker(), ctx.getDefender());
            default -> throw new IllegalArgumentException(
                    "RemoveAllConditionsEffect does not accept target " + target);
        };
    }
}
