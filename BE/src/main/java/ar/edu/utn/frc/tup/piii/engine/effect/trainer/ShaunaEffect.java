package ar.edu.utn.frc.tup.piii.engine.effect.trainer;

import ar.edu.utn.frc.tup.piii.engine.effect.DeckShuffler;
import ar.edu.utn.frc.tup.piii.engine.effect.EffectContext;
import ar.edu.utn.frc.tup.piii.engine.effect.TrainerEffectStrategy;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;

/**
 * Shauna (xy1-127, Partidario): shuffle your hand into your deck, then draw 5.
 *
 * <p>Reads the actor from the {@link GameState} (it acts on the current player
 * only) and asks for no selection, so the {@link EffectContext} is unused. The
 * deck is shuffled through an injected {@link DeckShuffler} so the resulting
 * order is deterministic under test (RNF-04). If the deck runs out mid-draw it
 * stops; the deck-out loss condition belongs to the VictoryConditionChecker.</p>
 */
public final class ShaunaEffect implements TrainerEffectStrategy {

    private static final String CARD_ID = "xy1-127";
    private static final int CARDS_TO_DRAW = 5;

    private final DeckShuffler shuffler;

    public ShaunaEffect(DeckShuffler shuffler) {
        this.shuffler = shuffler;
    }

    @Override
    public String cardId() {
        return CARD_ID;
    }

    @Override
    public void apply(GameState state, EffectContext context) {
        PlayerState player = state.getPlayers().get(state.getCurrentPlayer());
        player.getDeckPile().addAll(player.getHand());
        player.getHand().clear();
        shuffler.shuffle(player.getDeckPile());
        for (int i = 0; i < CARDS_TO_DRAW; i++) {
            Card drawn = player.getDeckPile().pollFirst();
            if (drawn == null) {
                break;
            }
            player.getHand().add(drawn);
        }
    }
}
