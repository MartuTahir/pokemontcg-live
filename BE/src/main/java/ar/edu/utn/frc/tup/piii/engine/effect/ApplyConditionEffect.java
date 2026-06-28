package ar.edu.utn.frc.tup.piii.engine.effect;

import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.effect.ability.passive.PassiveAbilityRegistry;
import ar.edu.utn.frc.tup.piii.engine.effect.ability.passive.PassiveContext;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import ar.edu.utn.frc.tup.piii.engine.model.status.StatusCondition;
import ar.edu.utn.frc.tup.piii.engine.status.StatusEffectManager;
import java.util.List;

/**
 * Post-damage strategy (RF-01c step 7) that leaves a {@link StatusCondition}
 * on one or both Active Pokémon, depending on the {@link Target}. One leaf
 * covers every status-condition attack in XY1 — variants like "apply to the
 * defender", "apply to the attacker" or "apply to both" differ only in the
 * {@code target} argument.
 *
 * <p>Compatibility rules between conditions (RF-01e mutual exclusions and
 * replacements) stay inside {@link StatusEffectManager}; this strategy only
 * resolves the targets and delegates one apply call per resolved card.</p>
 */
public final class ApplyConditionEffect implements AttackEffectStrategy {

    private final StatusEffectManager statusEffects;
    private final Target target;
    private final StatusCondition condition;
    private final PassiveAbilityRegistry passiveRegistry;

    public ApplyConditionEffect(
            StatusEffectManager statusEffects,
            Target target,
            StatusCondition condition,
            PassiveAbilityRegistry passiveRegistry) {
        this.statusEffects = statusEffects;
        this.target = target;
        this.condition = condition;
        this.passiveRegistry = passiveRegistry;
    }

    @Override
    public void applyPostDamage(AttackContext ctx) {
        for (CardInPlay card : resolve(target, ctx)) {
            PlayerState ownerSide = ownerOf(card, ctx);
            PassiveContext passiveCtx = PassiveContext.builder()
                    .attacker(ctx.getAttacker())
                    .defender(ctx.getDefender())
                    .attackerSide(ctx.getAttackerSide())
                    .defenderSide(ctx.getDefenderSide())
                    .build();
            if (passiveRegistry.blocksConditionOn(passiveCtx, ownerSide, card, condition)) {
                continue;
            }
            statusEffects.apply(card, condition);
        }
    }

    private static PlayerState ownerOf(CardInPlay card, AttackContext ctx) {
        if (card == ctx.getDefender()) {
            return ctx.getDefenderSide();
        }
        return ctx.getAttackerSide();
    }

    private static List<CardInPlay> resolve(Target target, AttackContext ctx) {
        return switch (target) {
            case DEFENDER -> List.of(ctx.getDefender());
            case ATTACKER -> List.of(ctx.getAttacker());
            case BOTH_ACTIVE -> List.of(ctx.getAttacker(), ctx.getDefender());
            default -> throw new IllegalArgumentException(
                    "ApplyConditionEffect no acepta el target " + target);
        };
    }
}
