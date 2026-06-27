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
                            List<String> deckTargetCardIds) {

    private static final EffectContext NONE = new EffectContext(List.of(), null, List.of());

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
        return new EffectContext(List.of(targets), null, List.of());
    }

    /** Context that targets a card in the current player's discard pile (#402). */
    public static EffectContext withDiscardTarget(String discardTargetCardId, TargetRef... targets) {
        return new EffectContext(List.of(targets), discardTargetCardId, List.of());
    }

    /** Context that targets cards in the current player's deck (#445). */
    public static EffectContext withDeckTargets(List<String> ids) {
        return new EffectContext(List.of(), null, ids);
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
