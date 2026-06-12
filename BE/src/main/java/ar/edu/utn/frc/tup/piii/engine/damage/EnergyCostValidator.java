package ar.edu.utn.frc.tup.piii.engine.damage;

import ar.edu.utn.frc.tup.piii.engine.action.ValidationResult;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Attack;

/**
 * Validates that an attacking Pokémon has the energy required to use an attack
 * (RF-01c step 1, "Validar Energía"; game-rules.md).
 *
 * <p>This is the pure rule behind step 1 of the attack pipeline: it does not
 * mutate state, it only answers whether the attacker's attached energies cover
 * the attack's {@code energyCost}. The {@code DamageCalculator}/pipeline is
 * expected to wrap it as the first {@code AttackHandler} and abort the chain on
 * an invalid result. Keeping it as a standalone, side-effect-free validator
 * also lets the action/UI layer reuse it to enable or disable the "Atacar"
 * button (Dependency Inversion).</p>
 *
 * <p>Colorless cost is paid by ANY energy; a typed cost (e.g. {@code FIRE}) can
 * only be paid by matching energy. Special energies are out of scope.</p>
 */
@FunctionalInterface
public interface EnergyCostValidator {

    /**
     * Checks the attacker's attached energies against the attack's cost.
     *
     * @param attacker the Pokémon declaring the attack (its attached energies
     *     pay the cost)
     * @param attack   the attack being declared
     * @return {@link ValidationResult#ok()} when the cost is fully covered, or
     *     {@link ValidationResult#invalid(String)} with an actionable RNF-06
     *     message naming what is missing
     */
    ValidationResult validate(CardInPlay attacker, Attack attack);
}
