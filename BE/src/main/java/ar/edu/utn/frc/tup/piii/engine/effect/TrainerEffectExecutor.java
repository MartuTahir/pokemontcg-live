package ar.edu.utn.frc.tup.piii.engine.effect;

import ar.edu.utn.frc.tup.piii.engine.action.TargetRef;
import ar.edu.utn.frc.tup.piii.engine.action.ValidationResult;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.event.PlayCardEvent;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import ar.edu.utn.frc.tup.piii.engine.model.state.StadiumInPlay;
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
 *   <li><b>Objeto</b> — unlimited per turn, so no flag is set. The AS Táctico
 *       subtype does not apply to xy1 and was removed from the domain (#82).</li>
 * </ul>
 *
 * <p>Stadium and Tool cards are placement, not an immediate effect, so their
 * strategies' {@code apply} is a no-op and the placement happens here.</p>
 */
public class TrainerEffectExecutor {

    private final TrainerEffectRegistry registry;
    private final MatchEventPublisher eventPublisher;

    public TrainerEffectExecutor(TrainerEffectRegistry registry, MatchEventPublisher eventPublisher) {
        this.registry = registry;
        this.eventPublisher = eventPublisher;
    }

    /**
     * Convenience overload for Trainers that require no selection: delegates
     * with {@link EffectContext#none()}.
     *
     * @param state       current match state, mutated in place when the effect runs
     * @param trainerCard the Trainer card being played
     * @return same contract as {@link #execute(GameState, Card, EffectContext)}
     */
    public ValidationResult execute(GameState state, Card trainerCard) {
        return execute(state, trainerCard, EffectContext.none());
    }

    /**
     * Applies the effect of {@code trainerCard} for the current player and records
     * the play. The caller must have validated legality first.
     *
     * @param state       current match state, mutated in place when the effect runs
     * @param trainerCard the Trainer card being played
     * @param context     the player's declared targets for the effect, built from
     *                    the {@code PlayTrainerAction} by the caller (#101)
     * @return {@link ValidationResult#ok()} on success, or
     *         {@link ValidationResult#invalid(String)} with a clear message when no
     *         strategy is registered for the card (the engine is never broken)
     */
    public ValidationResult execute(GameState state, Card trainerCard, EffectContext context) {
        if (trainerCard == null || trainerCard.getId() == null) {
            return ValidationResult.invalid("Falta indicar la carta de Entrenador.");
        }
        Optional<EffectStrategy> strategy = registry.find(trainerCard.getId());
        if (strategy.isEmpty()) {
            return ValidationResult.invalid(
                    "No hay una estrategia de efecto registrada para la carta '"
                            + trainerCard.getId() + "'.");
        }
        // La carta sale de la mano ANTES de correr el efecto (#412). El orden
        // importa: efectos como Profesor Sycamore descartan toda la mano en
        // apply(); si la carta siguiera en mano se descartaría dos veces (una por
        // el efecto y otra por recordPlay). Removerla acá deja a recordPlay sólo el
        // destino. Mismo criterio de hand-removal que placeBasic()/attachEnergy().
        state.getPlayers().get(state.getCurrentPlayer()).getHand().remove(trainerCard);
        // Capturamos el nombre del target ANTES de aplicar el efecto (#402): algunos
        // efectos mueven o descartan el Pokémon (Cassius), así que después de apply
        // la referencia ya no existe en la pizarra.
        String targetName = resolveTargetName(state, context);
        strategy.get().apply(state, context);
        recordPlay(state, trainerCard, context);
        eventPublisher.publish(new PlayCardEvent(
                state.getCurrentPlayer(),
                trainerCard.getId(),
                trainerCard.getName(),
                targetName));
        return ValidationResult.ok();
    }

    /**
     * Resolves the human-readable name of the card the player targeted, for the
     * {@link PlayCardEvent} narration (#402). Tries the board first (Super Potion,
     * Muscle Band, ...) and falls back to the discard pile (Max Revive). Returns
     * {@code null} for effects that target nothing.
     */
    private static String resolveTargetName(GameState state, EffectContext context) {
        return context.resolvePrimary(state)
                .map(CardInPlay::getCard)
                .map(Card::getName)
                .or(() -> context.resolveDiscardTarget(state).map(Card::getName))
                .orElse(null);
    }

    /**
     * Destino y bookkeeping por subtipo (RF-02). La carta ya fue removida de la
     * mano en {@link #execute}; acá sólo se decide a dónde va y se marcan los flags
     * de límite por turno.
     */
    private void recordPlay(GameState state, Card trainerCard, EffectContext context) {
        PlayerState ps = state.getPlayers().get(state.getCurrentPlayer());
        switch (trainerCard.getType()) {
            case ENTRENADOR_PARTIDARIO -> {
                ps.getDiscardPile().add(trainerCard);
                ps.setSupporterPlayedThisTurn(true);
            }
            case ENTRENADOR_ESTADIO -> replaceStadium(state, ps, trainerCard);
            case ENTRENADOR_HERRAMIENTA -> attachTool(state, ps, trainerCard, context);
            // Objeto es ilimitado por turno (RF-02), no marca flag. El subtipo AS
            // Táctico no aplica a xy1 y fue removido del dominio (#82).
            case ENTRENADOR_OBJETO -> ps.getDiscardPile().add(trainerCard);
            default -> { } // no es una carta de Entrenador; el validador ya lo rechaza
        }
    }

    /**
     * RF-02: a new Stadium replaces the one in play; the previous Stadium is
     * discarded to <em>its owner's</em> discard pile (#100) — the shared field
     * tracks who placed it, so a rival's Stadium never lands in the current
     * player's discard. The new Stadium is registered under the current player.
     */
    private void replaceStadium(GameState state, PlayerState ps, Card stadium) {
        StadiumInPlay previous = state.getSharedField();
        if (previous != null) {
            state.getPlayers().get(previous.getOwner()).getDiscardPile().add(previous.getCard());
        }
        state.setSharedField(StadiumInPlay.builder()
                .card(stadium)
                .owner(state.getCurrentPlayer())
                .build());
        ps.setStadiumPlayedThisTurn(true);
    }

    /**
     * RF-02: a Tool is equipped to the player's chosen Pokémon — Active or any
     * Bench slot (#107), max 1 Tool per Pokémon.
     *
     * <p>The target is the primary {@link EffectContext} entry. Two cases are
     * intentionally kept apart so a bypassed validator does not silently attach
     * the Tool to the wrong Pokémon:</p>
     * <ul>
     *   <li>no target declared (pre-#107 callers) → fall back to the Active;</li>
     *   <li>target declared but unresolvable (e.g. out-of-range bench index) →
     *       do not attach anywhere. In a well-behaved flow the
     *       {@code RuleValidator} already rejected it; this branch is purely
     *       defensive and must fail fast rather than guess.</li>
     * </ul>
     */
    private void attachTool(GameState state, PlayerState ps, Card tool, EffectContext context) {
        Optional<TargetRef> declared = context.primaryTarget();
        CardInPlay target = declared.isEmpty()
                ? ps.getActivePokemon()
                : EffectContext.resolve(state, declared.get()).orElse(null);
        if (target != null) {
            target.setAttachedTool(tool);
        }
    }
}
