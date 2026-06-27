package ar.edu.utn.frc.tup.piii.engine.effect.trainer;

import static org.assertj.core.api.Assertions.assertThat;

import ar.edu.utn.frc.tup.piii.engine.effect.DeckShuffler;
import ar.edu.utn.frc.tup.piii.engine.effect.EffectContext;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.CardType;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Professor's Letter (xy1-123): search the deck for up to 2 basic Energy, put
 * them into the hand, then shuffle. Only {@code ENERGIA_BASICA} qualifies.
 */
class ProfessorsLetterEffectTest {

    private final boolean[] shuffled = {false};
    private final DeckShuffler shuffler = deck -> shuffled[0] = true;
    private final ProfessorsLetterEffect effect = new ProfessorsLetterEffect(shuffler);

    @Test
    @DisplayName("xy1-123 — declara su id de carta como clave del registry")
    void cardId_isProfessorsLetter() {
        assertThat(effect.cardId()).isEqualTo("xy1-123");
    }

    @Test
    @DisplayName("xy1-123 — toma 2 Energías Básicas del mazo a la mano y baraja")
    void apply_takesUpTo2BasicEnergiesToHand() {
        Deque<Card> deck = deck(
                pokemon("xy1-1"), energy("e1"), pokemon("xy1-2"), energy("e2"), energy("e3"));
        PlayerState player = playerWith(deck);

        effect.apply(gameWith(player), EffectContext.none());

        assertThat(shuffled[0]).isTrue();
        assertThat(player.getHand()).extracting(Card::getId).containsExactly("e1", "e2");
        assertThat(player.getDeckPile()).extracting(Card::getId)
                .containsExactlyInAnyOrder("xy1-1", "xy1-2", "e3"); // e3 stays, only 2 taken
    }

    @Test
    @DisplayName("xy1-123 — con menos de 2 Energías Básicas toma las que hay")
    void apply_takesWhatItCan_whenFewerThanTwo() {
        PlayerState player = playerWith(deck(pokemon("xy1-1"), energy("e1")));

        effect.apply(gameWith(player), EffectContext.none());

        assertThat(player.getHand()).extracting(Card::getId).containsExactly("e1");
        assertThat(player.getDeckPile()).extracting(Card::getId).containsExactly("xy1-1");
    }

    @Test
    @DisplayName("xy1-123 — sin Energías Básicas: no toma nada pero igual baraja")
    void apply_takesNothingButStillShuffles_whenNoBasicEnergy() {
        PlayerState player = playerWith(deck(pokemon("xy1-1"), pokemon("xy1-2")));

        effect.apply(gameWith(player), EffectContext.none());

        assertThat(player.getHand()).isEmpty();
        assertThat(player.getDeckPile()).hasSize(2);
        assertThat(shuffled[0]).isTrue();
    }

    @Test
    @DisplayName("xy1-123 — con deckTargetCardIds toma exactamente las 2 Energías indicadas")
    void apply_withDeckTargets_takesTwoSpecificEnergies() {
        // mazo: e1, e2, e3 — el jugador eligió e1 y e3 (no e2)
        Deque<Card> deck = deck(energy("e1"), energy("e2"), energy("e3"), pokemon("xy1-1"));
        PlayerState player = playerWith(deck);

        effect.apply(gameWith(player), EffectContext.withDeckTargets(List.of("e1", "e3")));

        assertThat(player.getHand()).extracting(Card::getId).containsExactlyInAnyOrder("e1", "e3");
        assertThat(player.getDeckPile()).extracting(Card::getId)
                .containsExactlyInAnyOrder("e2", "xy1-1");
        assertThat(shuffled[0]).isTrue();
    }

    @Test
    @DisplayName("xy1-123 — con deckTargetCardIds de 1 sola carta toma solo esa")
    void apply_withDeckTargets_takesOneSpecificEnergy() {
        Deque<Card> deck = deck(energy("e1"), energy("e2"), pokemon("xy1-1"));
        PlayerState player = playerWith(deck);

        effect.apply(gameWith(player), EffectContext.withDeckTargets(List.of("e2")));

        assertThat(player.getHand()).extracting(Card::getId).containsExactly("e2");
        assertThat(player.getDeckPile()).extracting(Card::getId)
                .containsExactlyInAnyOrder("e1", "xy1-1");
    }

    @Test
    @DisplayName("xy1-123 — deckTargetCardIds vacío: fallback al comportamiento automático")
    void apply_withEmptyDeckTargets_fallsBackToAutomatic() {
        Deque<Card> deck = deck(
                pokemon("xy1-1"), energy("e1"), pokemon("xy1-2"), energy("e2"), energy("e3"));
        PlayerState player = playerWith(deck);

        effect.apply(gameWith(player), EffectContext.withDeckTargets(List.of()));

        assertThat(player.getHand()).extracting(Card::getId).containsExactly("e1", "e2");
    }

    // ----- helpers -----

    private PlayerState playerWith(Deque<Card> deck) {
        return PlayerState.builder().hand(new ArrayList<>()).deckPile(deck).build();
    }

    private GameState gameWith(PlayerState current) {
        Map<Player, PlayerState> players = new EnumMap<>(Player.class);
        players.put(Player.ONE, current);
        return GameState.builder().players(players).currentPlayer(Player.ONE).build();
    }

    private static Card energy(String id) {
        return Card.builder().id(id).type(CardType.ENERGIA_BASICA).build();
    }

    private static Card pokemon(String id) {
        return Card.builder().id(id).type(CardType.POKEMON_BASICO).build();
    }

    private static Deque<Card> deck(Card... cards) {
        return new ArrayDeque<>(java.util.List.of(cards));
    }
}
