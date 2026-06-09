package ar.edu.utn.frc.tup.piii.engine.effect.trainer;

import ar.edu.utn.frc.tup.piii.engine.effect.DeckShuffler;
import ar.edu.utn.frc.tup.piii.engine.effect.EffectContext;
import ar.edu.utn.frc.tup.piii.engine.effect.TrainerEffectStrategy;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import java.util.Deque;
import java.util.Iterator;

/**
 * Evosoda (xy1-116, Objeto): search your deck for a card that evolves from 1 of
 * your Pokémon and put it onto that Pokémon (this counts as evolving it), then
 * shuffle your deck.
 *
 * <p>The Pokémon to evolve is the one chosen in the {@link EffectContext} (#101);
 * without an explicit target it falls back to the current player's Active (same
 * target + fallback pattern as {@link SuperPotionEffect}). It then searches the
 * deck for the first card whose {@code evolvesFrom} matches that Pokémon's name —
 * the evolution chain captured at import (see {@code Card.evolvesFrom}). Putting
 * the evolution onto the Pokémon keeps its damage, attached Energies and Tool,
 * removes its Special Conditions (evolving clears them, RF-01b) and marks it as
 * just-entered so it cannot evolve again this turn. The deck is shuffled through
 * an injected {@link DeckShuffler} afterward (RNF-04). With no matching evolution
 * in the deck nothing is put into play, but the deck is still shuffled as the
 * card instructs; the "you can't use this on a Pokémon put into play this turn /
 * on your first turn" preconditions are the {@code RuleValidator}'s concern.</p>
 */
public final class EvosodaEffect implements TrainerEffectStrategy {

    private static final String CARD_ID = "xy1-116";

    private final DeckShuffler shuffler;

    public EvosodaEffect(DeckShuffler shuffler) {
        this.shuffler = shuffler;
    }

    @Override
    public String cardId() {
        return CARD_ID;
    }

    @Override
    public void apply(GameState state, EffectContext context) {
        PlayerState player = state.getPlayers().get(state.getCurrentPlayer());
        CardInPlay target = context.resolvePrimary(state).orElseGet(player::getActivePokemon);
        if (target == null || target.getCard() == null || target.getCard().getName() == null) {
            return;
        }
        String baseName = target.getCard().getName();
        Deque<Card> deck = player.getDeckPile();

        Card evolution = takeFirstEvolutionOf(deck, baseName);
        if (evolution != null) {
            // Counts as evolving: swap the card, keep damage/Energies/Tool, clear
            // Special Conditions and block a second evolution this turn (RF-01b).
            target.setCard(evolution);
            target.getConditions().clear();
            target.setEnteredPlayThisTurn(true);
        }
        shuffler.shuffle(deck);
    }

    /** Removes and returns the first deck card that evolves from {@code baseName}, or null. */
    private static Card takeFirstEvolutionOf(Deque<Card> deck, String baseName) {
        for (Iterator<Card> it = deck.iterator(); it.hasNext();) {
            Card card = it.next();
            if (baseName.equals(card.getEvolvesFrom())) {
                it.remove();
                return card;
            }
        }
        return null;
    }
}
