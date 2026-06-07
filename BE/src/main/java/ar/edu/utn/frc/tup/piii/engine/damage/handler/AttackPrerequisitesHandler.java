package ar.edu.utn.frc.tup.piii.engine.damage.handler;

import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.damage.AttackHandler;
import ar.edu.utn.frc.tup.piii.engine.status.StatusEffectManager;

/**
 * Step 4 of RF-01c. Aborts the chain when the attacker is in a status that
 * prevents declaring an attack ({@code DORMIDO}, {@code PARALIZADO}, RF-01e).
 * Delegates the verdict to {@link StatusEffectManager#canAttack(CardInPlay)}
 * so the rule lives in a single place.
 *
 * <p>Attack-specific prerequisites (e.g. "discard an Energy from this Pokémon
 * to use") will be added on top of this handler via the
 * {@code AttackEffectStrategy} registry — that scope is part of #91 paths 3,
 * 5 and 7, not this one.</p>
 */
public class AttackPrerequisitesHandler implements AttackHandler {

    private final StatusEffectManager statusEffects;

    public AttackPrerequisitesHandler(StatusEffectManager statusEffects) {
        this.statusEffects = statusEffects;
    }

    @Override
    public void handle(AttackContext ctx) {
        if (!statusEffects.canAttack(ctx.getAttacker())) {
            ctx.setAborted(true);
        }
    }
}
