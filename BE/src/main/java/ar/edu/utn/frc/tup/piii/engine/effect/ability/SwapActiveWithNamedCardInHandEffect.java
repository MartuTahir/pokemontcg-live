package ar.edu.utn.frc.tup.piii.engine.effect.ability;

import ar.edu.utn.frc.tup.piii.engine.effect.AbilityEffectException;
import ar.edu.utn.frc.tup.piii.engine.effect.AbilityEffectStrategy;
import ar.edu.utn.frc.tup.piii.engine.effect.EffectContext;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import java.util.List;

/**
 * Replaces the current player's Active card with the first matching card in hand.
 *
 * <p>This is neither retreat nor evolution: the same {@link CardInPlay} instance
 * remains active, so damage, energies, tool, conditions, modifiers, turn state and
 * used abilities stay attached to the Pokemon in play. If several cards in hand
 * match {@code requiredCardName}, the first hand-order match is used.</p>
 */
public final class SwapActiveWithNamedCardInHandEffect implements AbilityEffectStrategy {

    private final String requiredCardName;

    public SwapActiveWithNamedCardInHandEffect(String requiredCardName) {
        this.requiredCardName = requiredCardName;
    }

    @Override
    public void apply(GameState state, EffectContext ctx) {
        PlayerState board = state.getPlayers().get(state.getCurrentPlayer());
        CardInPlay active = board.getActivePokemon();
        if (active == null) {
            throw new AbilityEffectException("No Active Pokemon available for Stance Change.");
        }
        List<Card> hand = board.getHand();
        for (int i = 0; i < hand.size(); i++) {
            Card candidate = hand.get(i);
            if (requiredCardName.equals(candidate.getName())) {
                Card original = active.getCard();
                Card incoming = hand.remove(i);
                active.setCard(incoming);
                hand.add(original);
                return;
            }
        }
        throw new AbilityEffectException(requiredCardName + " is not in hand.");
    }
}