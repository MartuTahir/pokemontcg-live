package ar.edu.utn.frc.tup.piii.engine.status;

import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.status.StatusCondition;
import java.util.List;

/**
 * Applies special conditions to a Pokémon in play and processes them between
 * turns in the fixed RF-01e order
 * ({@code ENVENENADO -> QUEMADO -> DORMIDO -> PARALIZADO}), enforcing the
 * compatibility rules: {@code DORMIDO}, {@code CONFUNDIDO} and
 * {@code PARALIZADO} are mutually exclusive; {@code QUEMADO} and
 * {@code ENVENENADO} are independent and may coexist with any other.
 *
 * <p>Core engine component, coverage target ≥ 90% (architecture.md).</p>
 */
public interface StatusEffectManager {

    /**
     * Applies a new condition to the given Pokémon, replacing any incompatible
     * condition per RF-01e. No-op if the condition is already present.
     *
     * @param target    the Pokémon in play receiving the condition
     * @param condition the condition to apply
     */
    void apply(CardInPlay target, StatusCondition condition);

    /**
     * Processes the between-turns effects of all active conditions on both
     * sides of the board, in the RF-01e order, mutating the state in place.
     * Called by the {@code TurnManager} during the {@code BETWEEN_TURNS} phase,
     * before the KO and victory checks.
     *
     * @param state current match state, mutated in place
     */
    void processBetweenTurns(GameState state);

    /**
     * Removes every active condition from the given Pokémon. Per RF-01e, all
     * special conditions are cleared when a Pokémon is retreated to the Bench or
     * evolves; this is a board-level transition that is not part of {@link #apply},
     * so the {@code TurnManager} (or the retreat/evolution flow) invokes it
     * explicitly.
     *
     * @param target the Pokémon in play whose conditions are cleared
     */
    void clear(CardInPlay target);

    /**
     * Whether the given Pokémon may declare an attack this turn (RF-01c step 4).
     * Returns {@code false} when the attacker carries any of the conditions that
     * block attacking per RF-01e: {@link StatusCondition#DORMIDO} or
     * {@link StatusCondition#PARALIZADO}. Read-only — does not mutate the target.
     *
     * <p>Single source of truth for the "can this Pokémon attack right now?"
     * predicate consumed by the {@code AttackPrerequisitesHandler}.</p>
     *
     * @param attacker the Pokémon attempting to attack
     * @return {@code true} when no blocking condition is active
     */
    default boolean canAttack(CardInPlay attacker) {
        List<StatusCondition> conditions = attacker.getConditions();
        return !conditions.contains(StatusCondition.DORMIDO)
                && !conditions.contains(StatusCondition.PARALIZADO);
    }
}
