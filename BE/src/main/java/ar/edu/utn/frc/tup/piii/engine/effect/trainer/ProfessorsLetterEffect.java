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
import java.util.Set;

/**
 * Professor's Letter (xy1-123, Objeto): search your deck for up to 2 basic
 * Energy cards, reveal them, put them into your hand, then shuffle your deck.
 *
 * <p>Best-effort search over the current player's deck: it takes the first up-to-2
 * {@link CardType#ENERGIA_BASICA} cards it finds (which Energy is taken is a
 * player choice the action layer does not yet carry; the deck is shuffled
 * afterward anyway, so the pick order is unobservable). The deck is shuffled
 * through an injected {@link DeckShuffler} for deterministic tests (RNF-04). With
 * fewer than 2 basic Energies in the deck it simply takes what it can.</p>
 */
public final class ProfessorsLetterEffect implements TrainerEffectStrategy {

    private static final String CARD_ID = "xy1-123";
    private static final int MAX_ENERGIES = 2;

    private final DeckShuffler shuffler;

    public ProfessorsLetterEffect(DeckShuffler shuffler) {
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
            applyWithTargets(player, deck, targets);
        } else {
            applyAutomatic(player, deck);
        }
    }

    private void applyWithTargets(PlayerState player, Deque<Card> deck, List<String> targetIds) {
        Set<String> wanted = new java.util.HashSet<>(targetIds);
        List<Card> taken = new ArrayList<>();
        Iterator<Card> it = deck.iterator();
        while (it.hasNext() && taken.size() < MAX_ENERGIES) {
            Card card = it.next();
            if (wanted.contains(card.getId()) && card.getType() == CardType.ENERGIA_BASICA) {
                taken.add(card);
                it.remove();
            }
        }
        player.getHand().addAll(taken);
        shuffler.shuffle(deck);
    }

    private void applyAutomatic(PlayerState player, Deque<Card> deck) {
        List<Card> taken = new ArrayList<>();
        Iterator<Card> it = deck.iterator();
        while (it.hasNext() && taken.size() < MAX_ENERGIES) {
            Card card = it.next();
            if (card.getType() == CardType.ENERGIA_BASICA) {
                taken.add(card);
                it.remove();
            }
        }
        player.getHand().addAll(taken);
        shuffler.shuffle(deck);
    }
}
