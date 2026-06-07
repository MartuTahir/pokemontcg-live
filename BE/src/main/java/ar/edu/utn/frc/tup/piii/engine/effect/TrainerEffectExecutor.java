package ar.edu.utn.frc.tup.piii.engine.effect;

import ar.edu.utn.frc.tup.piii.engine.action.ValidationResult;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import java.util.Optional;

/**
 * Coordinates playing a Trainer card's effect (RF-02). It is the thin layer that
 * keeps the {@link TrainerEffectStrategy} implementations focused on a single
 * responsibility: each strategy only encodes <em>what its card does</em>, while
 * this executor owns the per-turn bookkeeping that is identical for every card of
 * a given Trainer subtype (Single Responsibility + DRY).
 *
 * <p>Whether a Trainer <em>may</em> be played (per-turn limits, phase, ownership)
 * is the {@code RuleValidator}'s job and must be checked before calling this
 * executor. Here we resolve the strategy, apply it, and then record the play:</p>
 * <ul>
 *   <li><b>Partidario</b> — marks the once-per-turn Supporter flag.</li>
 *   <li><b>Estadio</b> — replaces the shared Stadium, discarding the previous one,
 *       and marks the once-per-turn Stadium flag (RF-02: 1/turn, replaces).</li>
 *   <li><b>Herramienta</b> — attaches the Tool to the Active Pokémon (its bonus is
 *       applied later by the DamageCalculator, which reads {@code attachedTool}).</li>
 *   <li><b>Objeto</b> — unlimited per turn, so no flag is set. <b>AS Táctico</b> is
 *       a special Objeto subtype whose "≤1 per game" rule does not affect xy1
 *       (no AS Táctico exists in the set, #82); kept only for enum exhaustiveness.</li>
 * </ul>
 *
 * <p>Stadium and Tool cards are placement, not an immediate effect, so their
 * strategies' {@code apply} is a no-op and the placement happens here.</p>
 */
public class TrainerEffectExecutor {

    private final EffectRegistry registry;

    public TrainerEffectExecutor(EffectRegistry registry) {
        this.registry = registry;
    }

    /**
     * Applies the effect of {@code trainerCard} for the current player and records
     * the play. The caller must have validated legality first.
     *
     * @param state       current match state, mutated in place when the effect runs
     * @param trainerCard the Trainer card being played
     * @return {@link ValidationResult#ok()} on success, or
     *         {@link ValidationResult#invalid(String)} with a clear message when no
     *         strategy is registered for the card (the engine is never broken)
     */
    public ValidationResult execute(GameState state, Card trainerCard) {
        if (trainerCard == null || trainerCard.getId() == null) {
            return ValidationResult.invalid("Falta indicar la carta de Entrenador.");
        }
        Optional<EffectStrategy> strategy = registry.find(trainerCard.getId());
        if (strategy.isEmpty()) {
            return ValidationResult.invalid(
                    "No hay una estrategia de efecto registrada para la carta '"
                            + trainerCard.getId() + "'.");
        }
        strategy.get().apply(state);
        recordPlay(state, trainerCard);
        return ValidationResult.ok();
    }

    /** Per-subtype bookkeeping shared by every card of that subtype (RF-02). */
    private void recordPlay(GameState state, Card trainerCard) {
        PlayerState ps = state.getPlayers().get(state.getCurrentPlayer());
        switch (trainerCard.getType()) {
            case ENTRENADOR_PARTIDARIO -> ps.setSupporterPlayedThisTurn(true);
            case ENTRENADOR_ESTADIO -> replaceStadium(state, ps, trainerCard);
            case ENTRENADOR_HERRAMIENTA -> attachTool(ps, trainerCard);
            // Objeto es ilimitado por turno (RF-02), no marca flag. AS Táctico es un
            // subtipo de Objeto inexistente en xy1 (#82); va por exhaustividad del enum.
            case ENTRENADOR_OBJETO, ENTRENADOR_AS_TACTICO -> { }
            default -> { } // no es una carta de Entrenador; el validador ya lo rechaza
        }
    }

    /**
     * RF-02: a new Stadium replaces the one in play; the previous Stadium is
     * discarded. Owner tracking on the shared field is a future refinement, so the
     * replaced card goes to the current player's discard pile.
     */
    private void replaceStadium(GameState state, PlayerState ps, Card stadium) {
        Card previous = state.getSharedField();
        if (previous != null) {
            ps.getDiscardPile().add(previous);
        }
        state.setSharedField(stadium);
        ps.setStadiumPlayedThisTurn(true);
    }

    /**
     * RF-02: a Tool is equipped to the Active Pokémon (max 1 per Pokémon).
     *
     * <p>Legality (an Active exists, its Tool slot is free) is the
     * {@code RuleValidator}'s responsibility — this executor assumes an already
     * validated play. The null-Active guard here is purely defensive.</p>
     */
    private void attachTool(PlayerState ps, Card tool) {
        CardInPlay active = ps.getActivePokemon();
        if (active != null) {
            active.setAttachedTool(tool);
        }
    }
}
