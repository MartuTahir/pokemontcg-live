package ar.edu.utn.frc.tup.piii.engine.action;

import ar.edu.utn.frc.tup.piii.engine.model.card.Attack;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import java.util.List;

/**
 * The Active Pokémon attacks with one of its printed attacks (RF-01b, ATTACK
 * phase). Energy-cost validation for the specific attack is part of the damage
 * pipeline (#60 {@code AttackHandler}); the {@code RuleValidator} only checks
 * phase/timing and the special-condition block (DORMIDO / PARALIZADO).
 *
 * <p>{@code selectedTargets} carries the selections the attack's effect text
 * asks the attacker to declare before damage (#101, RF-01c step 3 — e.g. a
 * Benched Pokémon to hit). The facade copies them into
 * {@code AttackContext.selectedTargets}, where the attack's
 * {@code AttackEffectStrategy} reads them in {@code applySelections}. Empty
 * for attacks with no choice.</p>
 *
 * @param actor            the attacking player
 * @param attack           the printed attack being declared
 * @param selectedTargets  the attacker's declared targets, in selection order;
 *                         never null
 */
public record AttackAction(Player actor, Attack attack, List<TargetRef> selectedTargets)
        implements PlayerAction {

    public AttackAction {
        selectedTargets = selectedTargets == null ? List.of() : List.copyOf(selectedTargets);
    }

    /** Convenience for attacks that require no selection. */
    public AttackAction(Player actor, Attack attack) {
        this(actor, attack, List.of());
    }

    @Override public Type type() { return Type.ATTACK; }
}
