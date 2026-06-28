package ar.edu.utn.frc.tup.piii.engine.effect;

import ar.edu.utn.frc.tup.piii.engine.action.BoardPosition;
import ar.edu.utn.frc.tup.piii.engine.action.TargetRef;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import java.util.List;
import java.util.Optional;

public record EffectContext(List<TargetRef> targets, String discardTargetCardId,
                            List<String> deckTargetCardIds,
                            String handDiscardCardId,
                            BoardPosition abilitySourcePosition) {

    private static final EffectContext NONE =
            new EffectContext(List.of(), null, List.of(), null, null);

    public EffectContext {
        targets = targets == null ? List.of() : List.copyOf(targets);
        deckTargetCardIds = deckTargetCardIds == null ? List.of() : List.copyOf(deckTargetCardIds);
    }

    /** Context for effects that require no selection (shared instance). */
    public static EffectContext none() {
        return NONE;
    }

    /** Context with the given board targets in declaration order. */
    public static EffectContext of(TargetRef... targets) {
        return new EffectContext(List.of(targets), null, List.of(), null, null);
    }

    /** Context that targets a card in the current player's discard pile (#402). */
    public static EffectContext withDiscardTarget(String discardTargetCardId, TargetRef... targets) {
        return new EffectContext(List.of(targets), discardTargetCardId, List.of(), null, null);
    }

    /** Context that targets cards in the current player's deck (#445). */
    public static EffectContext withDeckTargets(List<String> ids) {
        return new EffectContext(List.of(), null, ids, null, null);
    }

    /** Context for activated abilities with optional pickers (#505). */
    public static EffectContext forAbility(
            List<TargetRef> targets, String handDiscardCardId, BoardPosition abilitySourcePosition) {
        return new EffectContext(
                targets == null ? List.of() : targets,
                null,
                List.of(),
                handDiscardCardId,
                abilitySourcePosition);
    }

    /** @return the first declared target, the common single-target case */
    public Optional<TargetRef> primaryTarget() {
        return targets.isEmpty() ? Optional.empty() : Optional.of(targets.get(0));
    }

    /** @return the chosen discard card id (#402), if any */
    public Optional<String> discardTarget() {
        return Optional.ofNullable(discardTargetCardId);
    }

    /** @return ids of the deck cards chosen by the player (#445); empty if not a deck-mode card */
    public List<String> deckTargets() {
        return deckTargetCardIds;
    }

    /** @return the id of the card chosen from the actor's hand to discard (#505); empty if not set */
    public Optional<String> handDiscardTarget() {
        return Optional.ofNullable(handDiscardCardId);
    }

    /** @return the source slot of the ability that built this context (#505); empty if not an ability context */
    public Optional<BoardPosition> abilitySource() {
        return Optional.ofNullable(abilitySourcePosition);
    }

    /**
     * Resolves {@link #handDiscardCardId} to the matching {@link Card} in the current
     * player's hand (#505). Returns empty when the id is null or not found.
     */
    public Optional<Card> resolveHandDiscardCard(GameState state) {
        if (handDiscardCardId == null) return Optional.empty();
        PlayerState p = state.getPlayers().get(state.getCurrentPlayer());
        return p == null ? Optional.empty()
                : p.getHand().stream()
                        .filter(c -> handDiscardCardId.equals(c.getId()))
                        .findFirst();
    }

    public Optional<CardInPlay> resolvePrimary(GameState state) {
        return primaryTarget().flatMap(target -> resolve(state, target));
    }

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
