package ar.edu.utn.frc.tup.piii.engine.knockout;

import ar.edu.utn.frc.tup.piii.engine.model.card.CardType;
import java.util.Objects;

/**
 * Prize-card reward per knocked-out Pokémon type (RF-01f, #537).
 *
 * <p>XY Rulebook §Prize Cards / Pokémon-EX: when a Pokémon-EX (including Mega
 * Evolution-EX) is Knocked Out, the opponent takes 2 Prize cards instead of 1.
 * Every other Pokémon awards exactly 1 Prize card.</p>
 *
 * <p>Single source of truth for the rule. Knockout-aggregation call sites must
 * sum {@link #forKnockout(CardType)} over their {@link KnockoutEvent}s instead
 * of counting them, so EX/MEGA_EX KOs are not silently collapsed to 1 prize.</p>
 */
public final class PrizeReward {

    private PrizeReward() {}

    public static int forKnockout(CardType type) {
        Objects.requireNonNull(type, "type");
        return switch (type) {
            case POKEMON_EX, MEGA_EX -> 2;
            default -> 1;
        };
    }
}
