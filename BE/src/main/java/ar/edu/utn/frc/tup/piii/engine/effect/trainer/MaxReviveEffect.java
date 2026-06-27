package ar.edu.utn.frc.tup.piii.engine.effect.trainer;

import ar.edu.utn.frc.tup.piii.engine.effect.EffectContext;
import ar.edu.utn.frc.tup.piii.engine.effect.TrainerEffectStrategy;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.CardType;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;

/**
 * Max Revive (xy1-120, Objeto): put a Pokémon from your discard pile on top of
 * your deck.
 *
 * <p>The recovered Pokémon is the one chosen by the player via {@link
 * EffectContext#discardTarget()} (#402). When the player did not declare one —
 * older clients, BE-driven tests — the strategy falls back to the first Pokémon
 * found in the discard pile, so a missing selection is never a crash. Whichever
 * card is chosen lands on the <em>top</em> of the deck ({@code addFirst}, since
 * draws take from the top); legality (there is a Pokémon to recover) is the
 * {@code RuleValidator}'s concern, so with no Pokémon in the discard or a
 * declared target that is not a Pokémon this is a safe no-op. There is no
 * shuffle — the card places the Pokémon on top.</p>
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
        Optional<String> declared = context.discardTarget();
        if (declared.isPresent()) {
            recoverDeclared(discard, declared.get(), player);
            return;
        }
        recoverFirstPokemon(discard, player);
    }

    private static void recoverDeclared(List<Card> discard, String cardId, PlayerState player) {
        for (Iterator<Card> it = discard.iterator(); it.hasNext();) {
            Card card = it.next();
            if (cardId.equals(card.getId()) && isPokemon(card.getType())) {
                it.remove();
                player.getDeckPile().addFirst(card);
                return;
            }
        }
    }

    private static void recoverFirstPokemon(List<Card> discard, PlayerState player) {
        for (Iterator<Card> it = discard.iterator(); it.hasNext();) {
            Card card = it.next();
            if (isPokemon(card.getType())) {
                it.remove();
                player.getDeckPile().addFirst(card);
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
