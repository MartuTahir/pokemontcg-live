package ar.edu.utn.frc.tup.piii.engine.effect.ability;

import ar.edu.utn.frc.tup.piii.engine.action.BoardPosition;
import ar.edu.utn.frc.tup.piii.engine.effect.AbilityEffectException;
import ar.edu.utn.frc.tup.piii.engine.effect.AbilityEffectStrategy;
import ar.edu.utn.frc.tup.piii.engine.effect.CardFilter;
import ar.edu.utn.frc.tup.piii.engine.effect.DeckSearchSpec;
import ar.edu.utn.frc.tup.piii.engine.effect.EffectContext;
import ar.edu.utn.frc.tup.piii.engine.effect.SearchDestination;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import ar.edu.utn.frc.tup.piii.engine.model.state.TriggerKind;
import ar.edu.utn.frc.tup.piii.engine.model.state.TurnPhase;
import ar.edu.utn.frc.tup.piii.engine.model.status.StatusCondition;

/**
 * Inkay (xy1-52) — Upside-Down Evolution: if Inkay is CONFUSED and there is
 * at least 1 Malamar in the deck, enter {@code AWAIT_DECK_SEARCH} with
 * {@code SearchDestination.EVOLVE_FROM_DECK} so the player can pick the Malamar
 * from the deck and evolve Inkay in-place (#505).
 *
 * <p>This strategy only validates preconditions and sets the pending state.
 * The actual slot mutation (swap card, clear conditions, set enteredPlayThisTurn,
 * fire onEnterPlay passives) happens in
 * {@code DefaultGameEngine.resolveDeckSearch()} when the player submits the
 * {@code DeckSearchResultAction}. Mark-used and {@code AbilityUsedEvent} are
 * emitted by {@code DefaultGameEngine.useAbility()} after this method returns
 * without throwing — never inside the strategy itself.</p>
 */
public final class UpsideDownEvolutionEffect implements AbilityEffectStrategy {

    private final String evolutionCardName;

    /**
     * @param evolutionCardName exact catalog name of the evolution target (e.g. {@code "Malamar"})
     */
    public UpsideDownEvolutionEffect(String evolutionCardName) {
        this.evolutionCardName = evolutionCardName;
    }

    @Override
    public void apply(GameState state, EffectContext ctx) {
        Player actor = state.getCurrentPlayer();
        PlayerState board = state.getPlayers().get(actor);

        // Resolve the source slot (the Inkay that owns the ability).
        BoardPosition sourcePos = ctx.abilitySource()
                .orElse(BoardPosition.active());
        CardInPlay sourceSlot = resolveSlot(board, sourcePos);

        // Precondition 1: source Pokémon must be CONFUSED.
        if (sourceSlot == null || !sourceSlot.getConditions().contains(StatusCondition.CONFUNDIDO)) {
            throw new AbilityEffectException(
                    "Upside-Down Evolution: " + evolutionCardName.replace("Malamar", "Inkay")
                            + " must be CONFUSED to use this ability.");
        }

        // Precondition 2: at least 1 evolution card by name must be in the deck.
        boolean hasMalamar = board.getDeckPile().stream()
                .anyMatch(c -> evolutionCardName.equals(c.getName()));
        if (!hasMalamar) {
            throw new AbilityEffectException(
                    "Upside-Down Evolution: no " + evolutionCardName + " found in the deck.");
        }

        // Both preconditions pass — set the pending state.
        state.setPendingDeckSearch(
                new DeckSearchSpec(1, CardFilter.byName(evolutionCardName),
                        SearchDestination.EVOLVE_FROM_DECK));
        state.setPendingTriggerKind(TriggerKind.ABILITY);
        state.setPendingTriggerSource(sourcePos);
        state.setCurrentPhase(TurnPhase.AWAIT_DECK_SEARCH);
        // Mark-used + AbilityUsedEvent: DefaultGameEngine.useAbility() handles them
        // after this method returns, so the event always fires before the deck-search
        // prompt is sent to the FE.
    }

    private static CardInPlay resolveSlot(PlayerState board, BoardPosition pos) {
        if (pos.slot() == BoardPosition.Slot.ACTIVE) {
            return board.getActivePokemon();
        }
        int i = pos.benchIndex();
        return (i >= 0 && i < board.getBench().size()) ? board.getBench().get(i) : null;
    }
}
