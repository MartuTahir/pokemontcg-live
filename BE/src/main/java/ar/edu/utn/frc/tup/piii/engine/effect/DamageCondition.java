package ar.edu.utn.frc.tup.piii.engine.effect;

import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.CardType;
import ar.edu.utn.frc.tup.piii.engine.model.card.ElementType;
import java.util.HashSet;
import java.util.Set;
import ar.edu.utn.frc.tup.piii.engine.model.status.StatusCondition;

/**
 * Condition guarding the conditional damage of the EXTRA_DAMAGE_IF family
 * (#466). Each attack text in the family ("does 30 more damage if the Defending
 * Pokémon is Asleep", "+20 for each Fire Energy attached", ...) maps to one
 * implementation. {@link ExtraDamageIfEffect} reads two facts from a condition:
 *
 * <ul>
 *   <li>{@link #matches(AttackContext)} — whether the bonus applies at all;</li>
 *   <li>{@link #unitsIn(AttackContext)} — how many times the per-unit bonus is
 *       counted. Fixed-bonus conditions return {@code 1} ("does 30 more"); "for
 *       each X" conditions return the count of X ("+20 for each Fire Energy").</li>
 * </ul>
 *
 * <p>Sealed so the family stays a closed, exhaustively-known set: a new attack
 * pattern means a new permitted case here, never an open-ended hierarchy. Cases
 * resolve their target Pokémon from the {@link AttackContext} at damage time, so
 * the same condition is reusable across every attack that shares the pattern.</p>
 */
public sealed interface DamageCondition {

    /** @return whether the conditional bonus applies for the current context. */
    boolean matches(AttackContext ctx);

    /**
     * @return the multiplier applied to the attack's per-unit bonus. Fixed
     *         conditions return {@code 1}; "for each" conditions return the
     *         count. Only meaningful when {@link #matches(AttackContext)} holds.
     */
    int unitsIn(AttackContext ctx);

    /**
     * Always applies, with a single unit. Used for the "Flip a coin. If heads,
     * this attack does N more damage" family, where the only gate is the flip
     * itself ({@link IfHeadsEffect}) and there is no game-state predicate; the
     * leaf simply adds its flat bonus once whenever the wrapper lets it run.
     */
    record Always() implements DamageCondition {
        @Override
        public boolean matches(AttackContext ctx) {
            return true;
        }

        @Override
        public int unitsIn(AttackContext ctx) {
            return 1;
        }
    }

    /**
     * "If the Defending Pokémon is {@code status}, this attack does N more
     * damage." Fixed bonus gated on a specific Special Condition.
     */
    record IfDefenderHasStatus(StatusCondition status) implements DamageCondition {
        public IfDefenderHasStatus {
            if (status == null) {
                throw new IllegalArgumentException("status must not be null");
            }
        }

        @Override
        public boolean matches(AttackContext ctx) {
            return ctx.getDefender().getConditions().contains(status);
        }

        @Override
        public int unitsIn(AttackContext ctx) {
            return 1;
        }
    }

    /**
     * "If the Defending Pokémon is affected by a Special Condition, this attack
     * does N more damage." Fixed bonus gated on the defender carrying any
     * condition at all (e.g. Conkeldurr "Wake-Up Slap").
     */
    record IfDefenderHasAnyStatus() implements DamageCondition {
        @Override
        public boolean matches(AttackContext ctx) {
            return !ctx.getDefender().getConditions().isEmpty();
        }

        @Override
        public int unitsIn(AttackContext ctx) {
            return 1;
        }
    }

    /**
     * "If {@code target} has any {@code energyType} Energy attached to it, this
     * attack does N more damage." Fixed bonus gated on the presence of at least
     * one Energy of the given type.
     */
    record IfHasAnyEnergyType(Target target, ElementType energyType) implements DamageCondition {
        public IfHasAnyEnergyType {
            requireActiveTarget(target);
            if (energyType == null) {
                throw new IllegalArgumentException("energyType must not be null");
            }
        }

        @Override
        public boolean matches(AttackContext ctx) {
            return countEnergies(pokemonAt(ctx, target), energyType) > 0;
        }

        @Override
        public int unitsIn(AttackContext ctx) {
            return 1;
        }
    }

    /**
     * "If your opponent has only {@code threshold} Prize cards left, this attack
     * does N more damage." Fixed bonus gated on the defending player's remaining
     * Prize count being at or below the threshold.
     */
    record IfOpponentLowPrizes(int threshold) implements DamageCondition {
        public IfOpponentLowPrizes {
            if (threshold < 0) {
                throw new IllegalArgumentException("threshold must not be negative");
            }
        }

        @Override
        public boolean matches(AttackContext ctx) {
            return ctx.getDefenderSide().getPrizeCards().size() <= threshold;
        }

        @Override
        public int unitsIn(AttackContext ctx) {
            return 1;
        }
    }

    /**
     * "If your opponent's Active Pokémon already has any damage counters on it,
     * this attack does N more damage." Fixed bonus gated on the defender being
     * already hurt (e.g. Skarmory-EX "Tailspin Piledriver").
     */
    record IfDefenderHasAnyDamageCounter() implements DamageCondition {
        @Override
        public boolean matches(AttackContext ctx) {
            return ctx.getDefender().getDamageCounters() > 0;
        }

        @Override
        public int unitsIn(AttackContext ctx) {
            return 1;
        }
    }

    /**
     * "If your opponent's Active Pokémon is a Pokémon-EX, this attack does N more
     * damage." Fixed bonus gated on the defender being an EX/Mega-EX (e.g.
     * Stoutland "Bite Off").
     */
    record IfDefenderIsEX() implements DamageCondition {
        @Override
        public boolean matches(AttackContext ctx) {
            CardType type = ctx.getDefender().getCard().getType();
            return type == CardType.POKEMON_EX || type == CardType.MEGA_EX;
        }

        @Override
        public int unitsIn(AttackContext ctx) {
            return 1;
        }
    }

    /**
     * "If your opponent's Active Pokémon is a {@code type} Pokémon, this attack
     * does N more damage." Fixed bonus gated on the defender's element (e.g.
     * Weedle "Leaf Munch" vs Grass Pokémon).
     */
    record IfDefenderHasType(ElementType type) implements DamageCondition {
        public IfDefenderHasType {
            if (type == null) {
                throw new IllegalArgumentException("type must not be null");
            }
        }

        @Override
        public boolean matches(AttackContext ctx) {
            return ctx.getDefender().getCard().getElementType() == type;
        }

        @Override
        public int unitsIn(AttackContext ctx) {
            return 1;
        }
    }

    /**
     * "If {@code pokemonName} is on your Bench, this attack does N more damage."
     * Fixed bonus gated on the attacker having a specific Benched Pokémon (e.g.
     * Solrock "Cosmic Spin" with Lunatone benched).
     */
    record IfBenchHas(String pokemonName) implements DamageCondition {
        public IfBenchHas {
            if (pokemonName == null || pokemonName.isBlank()) {
                throw new IllegalArgumentException("pokemonName must not be blank");
            }
        }

        @Override
        public boolean matches(AttackContext ctx) {
            for (CardInPlay benched : ctx.getAttackerBench()) {
                if (benched != null && pokemonName.equals(benched.getCard().getName())) {
                    return true;
                }
            }
            return false;
        }

        @Override
        public int unitsIn(AttackContext ctx) {
            return 1;
        }
    }

    /**
     * "This attack does N more damage for each {@code energyType} Energy
     * attached to {@code target}." Per-unit bonus counted once per matching
     * Energy (e.g. Delphox "Blaze Ball", Lapras "Hydro Pump").
     */
    record PerEnergyAttached(Target target, ElementType energyType) implements DamageCondition {
        public PerEnergyAttached {
            requireActiveTarget(target);
            if (energyType == null) {
                throw new IllegalArgumentException("energyType must not be null");
            }
        }

        @Override
        public boolean matches(AttackContext ctx) {
            return unitsIn(ctx) > 0;
        }

        @Override
        public int unitsIn(AttackContext ctx) {
            return countEnergies(pokemonAt(ctx, target), energyType);
        }
    }

    /**
     * "This attack does N more damage for each damage counter on {@code
     * target}." Per-unit bonus counted once per damage counter.
     */
    record PerDamageCounter(Target target) implements DamageCondition {
        public PerDamageCounter {
            requireActiveTarget(target);
        }

        @Override
        public boolean matches(AttackContext ctx) {
            return unitsIn(ctx) > 0;
        }

        @Override
        public int unitsIn(AttackContext ctx) {
            return pokemonAt(ctx, target).getDamageCounters();
        }
    }

    /**
     * "This attack does N damage for each Energy attached to {@code target}",
     * regardless of element (#468). Per-unit bonus counted once per attached
     * Energy card (e.g. Wigglytuff "Balloon Barrage": 20× total Energy).
     */
    record PerTotalEnergyAttached(Target target) implements DamageCondition {
        public PerTotalEnergyAttached {
            requireActiveTarget(target);
        }

        @Override
        public boolean matches(AttackContext ctx) {
            return unitsIn(ctx) > 0;
        }

        @Override
        public int unitsIn(AttackContext ctx) {
            return pokemonAt(ctx, target).getAttachedEnergies().size();
        }
    }

    /**
     * "This attack does N damage for each of your Benched Pokémon" (#468). Per-unit
     * bonus counted once per non-null slot on the attacker's bench (e.g. Raichu
     * "Circle Circuit": 20× benched count).
     */
    record PerBenchedPokemon() implements DamageCondition {
        @Override
        public boolean matches(AttackContext ctx) {
            return unitsIn(ctx) > 0;
        }

        @Override
        public int unitsIn(AttackContext ctx) {
            int count = 0;
            for (CardInPlay benched : ctx.getAttackerBench()) {
                if (benched != null) {
                    count++;
                }
            }
            return count;
        }
    }

    /**
     * "This attack does N more damage for each different type of basic Energy
     * attached to {@code target}." Per-unit bonus counted once per distinct
     * basic-Energy element (e.g. Vivillon "Colorful Wind"). Special Energy cards
     * carry no element ({@code elementType == null}) and are not counted.
     */
    record PerDistinctBasicEnergyType(Target target) implements DamageCondition {
        public PerDistinctBasicEnergyType {
            requireActiveTarget(target);
        }

        @Override
        public boolean matches(AttackContext ctx) {
            return unitsIn(ctx) > 0;
        }

        @Override
        public int unitsIn(AttackContext ctx) {
            Set<ElementType> types = new HashSet<>();
            for (Card energy : pokemonAt(ctx, target).getAttachedEnergies()) {
                if (energy.getElementType() != null) {
                    types.add(energy.getElementType());
                }
            }
            return types.size();
        }
    }

    /** Resolves an active-Pokémon target to its {@link CardInPlay}. */
    private static CardInPlay pokemonAt(AttackContext ctx, Target target) {
        return switch (target) {
            case ATTACKER, OWN_ACTIVE -> ctx.getAttacker();
            case DEFENDER -> ctx.getDefender();
            default -> throw new IllegalArgumentException(
                    "DamageCondition target must be an active Pokémon, got: " + target);
        };
    }

    /** @return how many attached Energies of {@code energyType} the Pokémon has. */
    private static int countEnergies(CardInPlay pokemon, ElementType energyType) {
        int count = 0;
        for (Card energy : pokemon.getAttachedEnergies()) {
            if (energy.getElementType() == energyType) {
                count++;
            }
        }
        return count;
    }

    /** Guards constructors against targets that are not a single active Pokémon. */
    private static void requireActiveTarget(Target target) {
        if (target != Target.ATTACKER && target != Target.OWN_ACTIVE && target != Target.DEFENDER) {
            throw new IllegalArgumentException(
                    "DamageCondition target must be an active Pokémon, got: " + target);
        }
    }
}
