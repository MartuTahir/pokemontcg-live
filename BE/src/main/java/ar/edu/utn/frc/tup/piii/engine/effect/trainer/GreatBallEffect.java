package ar.edu.utn.frc.tup.piii.engine.effect.trainer;

import ar.edu.utn.frc.tup.piii.engine.effect.DeckShuffler;
import ar.edu.utn.frc.tup.piii.engine.effect.EffectContext;
import ar.edu.utn.frc.tup.piii.engine.effect.TrainerEffectStrategy;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.CardType;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import java.util.ArrayList;
import java.util.Deque;
import java.util.Iterator;
import java.util.List;

/**
 * Great Ball (xy1-118, Objeto): look at the top 7 cards of your deck, you may put
 * a Pokémon you find there into your hand, then shuffle the rest back.
 *
 * <p>Best-effort: it scans the top 7 cards and takes the first Pokémon into the
 * hand (which Pokémon is a player choice the action layer does not yet carry; the
 * deck is shuffled afterward, so the pick is unobservable). The looked-at cards
 * that were not taken are returned and the whole deck is shuffled through an
 * injected {@link DeckShuffler} for deterministic tests (RNF-04). With no Pokémon
 * in the top 7, nothing is taken and the cards are shuffled back.</p>
 */
public final class GreatBallEffect implements TrainerEffectStrategy {

    private static final String CARD_ID = "xy1-118";
    private static final int CARDS_TO_LOOK = 7;

    private final DeckShuffler shuffler;

    public GreatBallEffect(DeckShuffler shuffler) {
        this.shuffler = shuffler;
    }

    @Override
    public String cardId() {
        return CARD_ID;
    }

    @Override
    public void apply(GameState state, EffectContext context) {
        PlayerState player = state.getPlayers().get(state.getCurrentPlayer());
        Deque<Card> deck = player.getDeckPile();

        List<String> targets = context.deckTargets();
        if (!targets.isEmpty()) {
            applyWithTarget(player, deck, targets.get(0));
        } else {
            applyAutomatic(player, deck);
        }
    }

    private void applyWithTarget(PlayerState player, Deque<Card> deck, String targetId) {
        List<Card> top7 = new ArrayList<>();
        for (int i = 0; i < CARDS_TO_LOOK; i++) {
            Card card = deck.pollFirst();
            if (card == null) break;
            top7.add(card);
        }
        Card chosen = null;
        List<Card> rest = new ArrayList<>();
        for (Card card : top7) {
            if (chosen == null && targetId.equals(card.getId()) && isPokemon(card.getType())) {
                chosen = card;
            } else {
                rest.add(card);
            }
        }
        if (chosen != null) {
            player.getHand().add(chosen);
        }
        deck.addAll(rest);
        shuffler.shuffle(deck);
    }

    private void applyAutomatic(PlayerState player, Deque<Card> deck) {
        List<Card> looked = new ArrayList<>();
        for (int i = 0; i < CARDS_TO_LOOK; i++) {
            Card card = deck.pollFirst();
            if (card == null) break;
            looked.add(card);
        }
        for (Iterator<Card> it = looked.iterator(); it.hasNext();) {
            Card card = it.next();
            if (isPokemon(card.getType())) {
                player.getHand().add(card);
                it.remove();
                break;
            }
        }
        deck.addAll(looked);
        shuffler.shuffle(deck);
    }

    private static boolean isPokemon(CardType type) {
        return type == CardType.POKEMON_BASICO
                || type == CardType.POKEMON_FASE_1
                || type == CardType.POKEMON_FASE_2
                || type == CardType.POKEMON_EX
                || type == CardType.MEGA_EX;
    }
}
