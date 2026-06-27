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
 * Great Ball (xy1-118): look at the top 7, take the first Pokémon into the hand,
 * shuffle the rest back. A card deeper than the top 7 must never be reachable.
 */
class GreatBallEffectTest {

    private final boolean[] shuffled = {false};
    private final DeckShuffler shuffler = deck -> shuffled[0] = true;
    private final GreatBallEffect effect = new GreatBallEffect(shuffler);

    @Test
    @DisplayName("xy1-118 — declara su id de carta como clave del registry")
    void cardId_isGreatBall() {
        assertThat(effect.cardId()).isEqualTo("xy1-118");
    }

    @Test
    @DisplayName("xy1-118 — toma el primer Pokémon de las 7 de arriba y baraja el resto")
    void apply_takesFirstPokemonFromTop7() {
        // top 7 = e1,e2,POK,e3,e4,e5,e6 ; pok8 is the 8th card (out of reach).
        Deque<Card> deck = deck(
                energy("e1"), energy("e2"), pokemon("pok"), energy("e3"),
                energy("e4"), energy("e5"), energy("e6"), pokemon("pok8"));
        PlayerState player = playerWith(deck);

        effect.apply(gameWith(player), EffectContext.none());

        assertThat(shuffled[0]).isTrue();
        assertThat(player.getHand()).extracting(Card::getId).containsExactly("pok");
        assertThat(player.getDeckPile()).extracting(Card::getId)
                .containsExactlyInAnyOrder("e1", "e2", "e3", "e4", "e5", "e6", "pok8");
    }

    @Test
    @DisplayName("xy1-118 — sin Pokémon en las 7 de arriba: no toma nada y devuelve todo")
    void apply_takesNothing_whenNoPokemonInTop7() {
        Deque<Card> deck = deck(
                energy("e1"), energy("e2"), energy("e3"), energy("e4"),
                energy("e5"), energy("e6"), energy("e7"));
        PlayerState player = playerWith(deck);

        effect.apply(gameWith(player), EffectContext.none());

        assertThat(player.getHand()).isEmpty();
        assertThat(player.getDeckPile()).hasSize(7);
        assertThat(shuffled[0]).isTrue();
    }

    @Test
    @DisplayName("xy1-118 — un Pokémon en la 8va carta NO es alcanzable (solo mira 7)")
    void apply_doesNotReachEighthCard() {
        Deque<Card> deck = deck(
                energy("e1"), energy("e2"), energy("e3"), energy("e4"),
                energy("e5"), energy("e6"), energy("e7"), pokemon("pok8"));
        PlayerState player = playerWith(deck);

        effect.apply(gameWith(player), EffectContext.none());

        assertThat(player.getHand()).as("la 8va carta no se mira").isEmpty();
        assertThat(player.getDeckPile()).extracting(Card::getId).contains("pok8");
    }

    @Test
    @DisplayName("xy1-118 — con deckTargetCardIds elige exactamente la carta indicada")
    void apply_withDeckTarget_takesExactCard() {
        // mazo: e1, pok1, e2, pok2 — el jugador eligió pok2 (no el primero)
        Deque<Card> deck = deck(
                energy("e1"), pokemon("pok1"), energy("e2"), pokemon("pok2"),
                energy("e3"), energy("e4"), energy("e5"));
        PlayerState player = playerWith(deck);

        effect.apply(gameWith(player), EffectContext.withDeckTargets(List.of("pok2")));

        assertThat(player.getHand()).extracting(Card::getId).containsExactly("pok2");
        assertThat(player.getDeckPile()).extracting(Card::getId)
                .doesNotContain("pok2")
                .contains("pok1", "e1", "e2", "e3", "e4", "e5");
        assertThat(shuffled[0]).isTrue();
    }

    @Test
    @DisplayName("xy1-118 — con deckTargetCardIds fuera del top 7: no toma nada y shufflea igual")
    void apply_withDeckTarget_notInTop7_gracefullyDegrades() {
        // pok8 está en posición 8 — fuera del top 7
        Deque<Card> deck = deck(
                energy("e1"), energy("e2"), energy("e3"), energy("e4"),
                energy("e5"), energy("e6"), energy("e7"), pokemon("pok8"));
        PlayerState player = playerWith(deck);

        effect.apply(gameWith(player), EffectContext.withDeckTargets(List.of("pok8")));

        assertThat(player.getHand()).as("pok8 no está en top 7, no se toma").isEmpty();
        assertThat(shuffled[0]).isTrue();
        assertThat(player.getDeckPile()).extracting(Card::getId).contains("pok8");
    }

    @Test
    @DisplayName("xy1-118 — deckTargetCardIds vacío: fallback al comportamiento automático")
    void apply_withEmptyDeckTargets_fallsBackToAutomatic() {
        Deque<Card> deck = deck(
                energy("e1"), energy("e2"), pokemon("pok"), energy("e3"),
                energy("e4"), energy("e5"), energy("e6"));
        PlayerState player = playerWith(deck);

        effect.apply(gameWith(player), EffectContext.withDeckTargets(List.of()));

        assertThat(player.getHand()).extracting(Card::getId).containsExactly("pok");
        assertThat(shuffled[0]).isTrue();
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
