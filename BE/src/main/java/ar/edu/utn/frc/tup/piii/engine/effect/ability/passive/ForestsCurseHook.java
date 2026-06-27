package ar.edu.utn.frc.tup.piii.engine.effect.ability.passive;

import ar.edu.utn.frc.tup.piii.engine.event.AbilityTriggeredEvent;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.status.StatusCondition;

/**
 * Trevenant (xy1-55) — Forest's Curse.
 *
 * <p>While Trevenant is the owner's Active Pokémon, the opponent cannot play
 * Item Trainer cards. Bench presence has no effect — only Active counts.</p>
 */
public class ForestsCurseHook implements PassiveAbilityHook {

    public static final String ABILITY_NAME = "Forest's Curse";

    @Override
    public boolean blocksOpponentItem(PassiveContext ctx) {
        if (ctx.getEventPublisher() != null) {
            ctx.getEventPublisher().publish(new AbilityTriggeredEvent(
                    ownerName(ctx), ABILITY_NAME,
                    "Opponent cannot play Item cards while Trevenant is Active"));
        }
        return true;
    }

    @Override
    public boolean blocksConditionOn(PassiveContext ctx, CardInPlay target, StatusCondition condition) {
        return false;
    }

    private static String ownerName(PassiveContext ctx) {
        return ctx.getDefender() != null && ctx.getDefender().getCard() != null
                ? ctx.getDefender().getCard().getName()
                : "Trevenant";
    }
}
