package ar.edu.utn.frc.tup.piii.engine.effect.trainer;

import ar.edu.utn.frc.tup.piii.engine.effect.EffectContext;
import ar.edu.utn.frc.tup.piii.engine.effect.TrainerEffectStrategy;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import java.util.List;

/**
 * Super Potion (xy1-128, Objeto): heal 60 damage from one of your Pokémon, then
 * discard an Energy attached to it.
 *
 * <p>Heals the Pokémon chosen in the {@code EffectContext} (#101) — Active or
 * Bench; without an explicit target it falls back to the current player's
 * Active. Healing is capped at the damage present, and an attached Energy is
 * moved to the discard pile. With no resolvable target it is a safe no-op.</p>
 *
 * <p>The card's precondition ("the Pokémon must have an Energy attached") is the
 * {@code RuleValidator}'s concern, not this effect's. This effect is best-effort:
 * it heals what it can and discards an Energy only if one is attached, so on a
 * 0-damage target with Energy it still pays the Energy cost (legal per rules).</p>
 */
public final class SuperPotionEffect implements TrainerEffectStrategy {

    private static final String CARD_ID = "xy1-128";
    /** 60 HP healed equals 6 damage counters (each counter = 10 HP, RF-01c). */
    private static final int COUNTERS_HEALED = 6;

    @Override
    public String cardId() {
        return CARD_ID;
    }

    @Override
    public void apply(GameState state, EffectContext context) {
        PlayerState player = state.getPlayers().get(state.getCurrentPlayer());
        CardInPlay target = context.resolvePrimary(state)
                .orElseGet(player::getActivePokemon);
        if (target == null) {
            return;
        }
        int healed = Math.min(COUNTERS_HEALED, target.getDamageCounters());
        target.setDamageCounters(target.getDamageCounters() - healed);

        List<Card> energies = target.getAttachedEnergies();
        if (!energies.isEmpty()) {
            player.getDiscardPile().add(energies.remove(0));
        }
    }
}
