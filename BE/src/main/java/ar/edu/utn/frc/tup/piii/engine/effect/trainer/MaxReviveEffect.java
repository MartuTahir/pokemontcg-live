package ar.edu.utn.frc.tup.piii.engine.effect.trainer;

import ar.edu.utn.frc.tup.piii.engine.effect.EffectContext;
import ar.edu.utn.frc.tup.piii.engine.effect.TrainerEffectStrategy;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.CardType;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import java.util.Iterator;
import java.util.List;

/**
 * Max Revive (xy1-120, Objeto): put a Pokémon from your discard pile on top of
 * your deck.
 *
 * <p>Best-effort: it moves the first Pokémon found in the current player's
 * discard pile to the <em>top</em> of the deck ({@code addFirst}, since draws
 * take from the top). Which Pokémon is recovered is a player choice the action
 * layer does not yet carry; legality (there is a Pokémon to recover) is the
 * {@code RuleValidator}'s concern, so with no Pokémon in the discard this is a
 * safe no-op. There is no shuffle — the card places the Pokémon on top.</p>
 */
public final class MaxReviveEffect implements TrainerEffectStrategy {

    private static final String CARD_ID = "xy1-120";

    @Override
    public String cardId() {
        return CARD_ID;
    }

    @Override
    public void apply(GameState state, EffectContext context) {
        PlayerState player = state.getPlayers().get(state.getCurrentPlayer());
        List<Card> discard = player.getDiscardPile();
        for (Iterator<Card> it = discard.iterator(); it.hasNext();) {
            Card card = it.next();
            if (isPokemon(card.getType())) {
                it.remove();
                player.getDeckPile().addFirst(card); // on top of the deck
                return;
            }
        }
    }

    private static boolean isPokemon(CardType type) {
        return type == CardType.POKEMON_BASICO
                || type == CardType.POKEMON_FASE_1
                || type == CardType.POKEMON_FASE_2
                || type == CardType.POKEMON_EX;
    }
}
