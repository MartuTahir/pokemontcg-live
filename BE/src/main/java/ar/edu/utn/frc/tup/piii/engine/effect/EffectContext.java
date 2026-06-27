package ar.edu.utn.frc.tup.piii.engine.effect;

import ar.edu.utn.frc.tup.piii.engine.action.BoardPosition;
import ar.edu.utn.frc.tup.piii.engine.action.TargetRef;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import java.util.List;
import java.util.Optional;

/**
 * Selections the player declared for an effect (#101): the bridge between the
 * {@code PlayerAction} that transports the chosen {@link TargetRef}s and the
 * {@link EffectStrategy} that consumes them. Built by the caller (the
 * {@code GameEngine} facade / {@code TrainerEffectExecutor}) from the action —
 * targets never live in {@code GameState}, so no effect can read another
 * effect's leftovers.
 *
 * <p>Resolution is best-effort and read-only: a missing side, empty Active or
 * out-of-range Bench index resolves to {@link Optional#empty()}, never throws.
 * Target legality (existence, ownership, card-specific constraints) is the
 * {@code RuleValidator}'s job (#59) — strategies may assume a validated
 * action and still degrade safely without one.</p>
 *
 * <p>{@code discardTargetCardId} carries the id of a card the player chose from
 * their own discard pile (#402: Max Revive). {@code null} for effects that do
 * not target the discard.</p>
 *
 * @param targets             the chosen board targets in declaration order; never {@code null}
 * @param discardTargetCardId id of the chosen discard card, or {@code null}
 */
public record EffectContext(List<TargetRef> targets, String discardTargetCardId) {

    private static final EffectContext NONE = new EffectContext(List.of(), null);

    public EffectContext {
        targets = targets == null ? List.of() : List.copyOf(targets);
    }

    /** Context for effects that require no selection (shared instance). */
    public static EffectContext none() {
        return NONE;
    }

    /** Context with the given board targets in declaration order. */
    public static EffectContext of(TargetRef... targets) {
        return new EffectContext(List.of(targets), null);
    }

    /** Context that targets a card in the current player's discard pile (#402). */
    public static EffectContext withDiscardTarget(String discardTargetCardId, TargetRef... targets) {
        return new EffectContext(List.of(targets), discardTargetCardId);
    }

    /** @return the first declared target, the common single-target case */
    public Optional<TargetRef> primaryTarget() {
        return targets.isEmpty() ? Optional.empty() : Optional.of(targets.get(0));
    }

    /** @return the chosen discard card id (#402), if any */
    public Optional<String> discardTarget() {
        return Optional.ofNullable(discardTargetCardId);
    }

    /**
     * Resolves the primary target against the board.
     *
     * @param state current match state (read-only here)
     * @return the Pokémon-in-play at the primary target, if any
     */
    public Optional<CardInPlay> resolvePrimary(GameState state) {
        return primaryTarget().flatMap(target -> resolve(state, target));
    }

    /**
     * Resolves the discard-target card against the current player's discard pile.
     *
     * @param state current match state (read-only here)
     * @return the discarded {@link Card} matching {@code discardTargetCardId}, if any
     */
    public Optional<Card> resolveDiscardTarget(GameState state) {
        if (discardTargetCardId == null || state == null) {
            return Optional.empty();
        }
        PlayerState player = state.getPlayers().get(state.getCurrentPlayer());
        if (player == null) {
            return Optional.empty();
        }
        return player.getDiscardPile().stream()
                .filter(card -> discardTargetCardId.equals(card.getId()))
                .findFirst();
    }

    /**
     * Resolves a target reference to the Pokémon-in-play occupying that slot.
     *
     * @param state  current match state (read-only here)
     * @param target the slot reference to resolve; may be {@code null}
     * @return the occupant, or empty when the side/slot does not exist
     */
    public static Optional<CardInPlay> resolve(GameState state, TargetRef target) {
        if (target == null) {
            return Optional.empty();
        }
        PlayerState side = state.getPlayers().get(target.owner());
        if (side == null) {
            return Optional.empty();
        }
        if (target.position().slot() == BoardPosition.Slot.ACTIVE) {
            return Optional.ofNullable(side.getActivePokemon());
        }
        List<CardInPlay> bench = side.getBench();
        int index = target.position().benchIndex();
        if (bench == null || index < 0 || index >= bench.size()) {
            return Optional.empty();
        }
        return Optional.ofNullable(bench.get(index));
    }
}
