package ar.edu.utn.frc.tup.piii.engine.effect.trainer;

import ar.edu.utn.frc.tup.piii.engine.action.ValidationResult;
import ar.edu.utn.frc.tup.piii.engine.effect.DeckShuffler;
import ar.edu.utn.frc.tup.piii.engine.effect.EffectContext;
import ar.edu.utn.frc.tup.piii.engine.effect.TrainerEffectStrategy;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import java.util.Deque;

/**
 * Cassius (xy1-115, Partidario): shuffle 1 of your Pokémon and all cards attached
 * to it into your deck.
 *
 * <p>The Pokémon to remove is the one chosen in the {@link EffectContext} (#101);
 * without an explicit target it falls back to the current player's Active (see
 * {@link SuperPotionEffect} for the target + fallback pattern). Everything that
 * the Pokémon carries — its card, attached Energies and attached Tool — goes back
 * into the deck, which is then shuffled through an injected {@link DeckShuffler}
 * for deterministic tests (RNF-04). Removing the Active leaves the slot empty
 * (the player promotes a new Active next, owned by the TurnManager). With no
 * resolvable target it is a safe no-op.</p>
 */
public final class CassiusEffect implements TrainerEffectStrategy {

    private static final String CARD_ID = "xy1-115";

    private final DeckShuffler shuffler;

    public CassiusEffect(DeckShuffler shuffler) {
        this.shuffler = shuffler;
    }

    @Override
    public String cardId() {
        return CARD_ID;
    }

    /**
     * #535 — Si el target es el Activo propio y la Banca está vacía, mandar al
     * Activo al mazo dejaría al jugador sin Pokémon en juego y sin reemplazo
     * posible, bloqueando la partida. En ese escenario la jugada se rechaza.
     * Con Banca disponible o con un target de Banca el flujo sigue normal —
     * tras vaciar el Activo el motor entra en {@code AWAIT_REPLACEMENT} y el
     * jugador promueve desde la Banca.
     */
    @Override
    @SuppressWarnings("PMD.CompareObjectsWithEquals")
    public ValidationResult validate(GameState state, EffectContext context) {
        PlayerState player = state.getPlayers().get(state.getCurrentPlayer());
        if (player == null) {
            return ValidationResult.ok();
        }
        CardInPlay target = context.resolvePrimary(state).orElseGet(player::getActivePokemon);
        if (target == null) {
            return ValidationResult.ok();
        }
        boolean targetIsActive = target == player.getActivePokemon();
        boolean benchEmpty = player.getBench() == null || player.getBench().isEmpty();
        if (targetIsActive && benchEmpty) {
            return ValidationResult.invalid(
                    "No podés mandar al Activo al mazo: no tenés Pokémon en la Banca para reemplazarlo.");
        }
        return ValidationResult.ok();
    }

    @Override
    public void apply(GameState state, EffectContext context) {
        PlayerState player = state.getPlayers().get(state.getCurrentPlayer());
        CardInPlay target = context.resolvePrimary(state).orElseGet(player::getActivePokemon);
        if (target == null) {
            return;
        }

        Deque<Card> deck = player.getDeckPile();
        if (target.getCard() != null) {
            deck.add(target.getCard());
        }
        deck.addAll(target.getAttachedEnergies());
        if (target.getAttachedTool() != null) {
            deck.add(target.getAttachedTool());
        }

        removeFromBoard(player, target);
        shuffler.shuffle(deck);
    }

    /** Detaches the Pokémon from wherever it sits (Active or a Bench slot). */
    // Identity comparison is intentional: we look for the very same on-board
    // CardInPlay instance, not a value-equal one (CardInPlay has no value equals).
    @SuppressWarnings("PMD.CompareObjectsWithEquals")
    private void removeFromBoard(PlayerState player, CardInPlay target) {
        if (player.getActivePokemon() == target) {
            player.setActivePokemon(null);
            return;
        }
        player.getBench().remove(target);
    }
}
