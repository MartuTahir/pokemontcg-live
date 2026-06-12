package ar.edu.utn.frc.tup.piii.engine.effect.trainer;

import ar.edu.utn.frc.tup.piii.engine.effect.DeckShuffler;
import ar.edu.utn.frc.tup.piii.engine.effect.EffectContext;
import ar.edu.utn.frc.tup.piii.engine.effect.TrainerEffectStrategy;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;

/**
 * Red Card (xy1-124, Objeto): your opponent shuffles their hand into their deck
 * and draws 4 cards.
 *
 * <p>Acts on the <em>opponent</em> of the current player (read from the
 * {@link GameState}); it needs no selection, so the {@link EffectContext} is
 * unused. The opponent's deck is shuffled through an injected
 * {@link DeckShuffler} so the result is deterministic under test (RNF-04). If the
 * opponent's deck runs short the draw stops; the deck-out loss condition belongs
 * to the VictoryConditionChecker.</p>
 */
public final class RedCardEffect implements TrainerEffectStrategy {

    private static final String CARD_ID = "xy1-124";
    private static final int CARDS_TO_DRAW = 4;

    private final DeckShuffler shuffler;

    public RedCardEffect(DeckShuffler shuffler) {
        this.shuffler = shuffler;
    }

    @Override
    public String cardId() {
        return CARD_ID;
    }

    @Override
    public void apply(GameState state, EffectContext context) {
        PlayerState opponent = state.getPlayers().get(state.getCurrentPlayer().opponent());
        if (opponent == null) {
            return;
        }
        opponent.getDeckPile().addAll(opponent.getHand());
        opponent.getHand().clear();
        shuffler.shuffle(opponent.getDeckPile());
        for (int i = 0; i < CARDS_TO_DRAW; i++) {
            Card drawn = opponent.getDeckPile().pollFirst();
            if (drawn == null) {
                break;
            }
            opponent.getHand().add(drawn);
        }
    }
}
