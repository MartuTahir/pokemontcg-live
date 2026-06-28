package ar.edu.utn.frc.tup.piii.engine.effect.ability.passive;

import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.status.StatusCondition;

/**
 * Extension point for a single passive Pokémon ability. Each method is a hook
 * that fires at a specific moment in the engine pipeline; concrete implementations
 * override only the hooks they care about.
 *
 * <p>Only the hooks required by the five XY1 passives in #506 are defined here —
 * no speculative extension points.</p>
 */
public interface PassiveAbilityHook {

    /**
     * Called after damage counters are applied to the defender and KO status is known.
     * Used by Chesnaught (Spiky Shield) and Voltorb (Destiny Burst).
     */
    default void onDefenderTookDamage(PassiveContext ctx) {}

    /**
     * Called during damage calculation, after Weakness/Resistance and before tool reductions.
     * Implementors return the (possibly adjusted) damage; the default is a no-op passthrough.
     * Used by Furfrou (Fur Coat).
     */
    default int adjustIncomingDamage(PassiveContext ctx, int damageAfterWR) {
        return damageAfterWR;
    }

    /**
     * Called when the actor tries to play an Item Trainer card; the hook belongs to
     * a Pokémon on the opponent's side. Returns {@code true} to block the play.
     * Used by Trevenant (Forest's Curse).
     */
    default boolean blocksOpponentItem(PassiveContext ctx) {
        return false;
    }

    /**
     * Called before a {@link StatusCondition} is applied to {@code target}.
     * Returns {@code true} to prevent the condition from being applied.
     * Used by Slurpuff (Sweet Veil).
     */
    default boolean blocksConditionOn(PassiveContext ctx, CardInPlay target, StatusCondition condition) {
        return false;
    }

    /**
     * Called when this Pokémon (or any Pokémon on the same side) enters play.
     * Used by Slurpuff (Sweet Veil) to sweep conditions on entry.
     */
    default void onEnterPlay(PassiveContext ctx, CardInPlay self) {}

    /**
     * Called after an Energy card is attached to {@code target} on the same side.
     * Used by Slurpuff (Sweet Veil) to sweep conditions when Fairy Energy is attached.
     */
    default void onEnergyAttached(PassiveContext ctx, CardInPlay target) {}
}
