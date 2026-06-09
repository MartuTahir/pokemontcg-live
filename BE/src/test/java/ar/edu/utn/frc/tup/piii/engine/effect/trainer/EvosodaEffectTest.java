package ar.edu.utn.frc.tup.piii.engine.effect.trainer;

import static org.assertj.core.api.Assertions.assertThat;

import ar.edu.utn.frc.tup.piii.engine.effect.DeckShuffler;
import ar.edu.utn.frc.tup.piii.engine.effect.EffectContext;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.CardType;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import ar.edu.utn.frc.tup.piii.engine.model.status.StatusCondition;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Evosoda (xy1-116): search the deck for a card that evolves from the chosen
 * Pokémon and put it onto it (counts as evolving), then shuffle. Relies on the
 * {@code evolvesFrom} chain captured at import.
 */
class EvosodaEffectTest {

    private final boolean[] shuffled = {false};
    private final DeckShuffler shuffler = deck -> shuffled[0] = true;
    private final EvosodaEffect effect = new EvosodaEffect(shuffler);

    @Test
    @DisplayName("xy1-116 — declara su id de carta como clave del registry")
    void cardId_isEvosoda() {
        assertThat(effect.cardId()).isEqualTo("xy1-116");
    }

    @Test
    @DisplayName("xy1-116 — evoluciona el Activo con la Evolución del mazo, conservando daño y energías")
    void apply_evolvesActiveFromDeck() {
        CardInPlay active = CardInPlay.builder()
                .card(Card.builder().id("xy1-21").name("Charmander").type(CardType.POKEMON_BASICO).build())
                .damageCounters(3)
                .attachedEnergies(new ArrayList<>(List.of(energy("e1"))))
                .conditions(new ArrayList<>(List.of(StatusCondition.ENVENENADO)))
                .build();
        Card charmeleon = Card.builder()
                .id("xy1-18").name("Charmeleon").type(CardType.POKEMON_FASE_1)
                .evolvesFrom("Charmander").build();
        PlayerState player = PlayerState.builder()
                .activePokemon(active)
                .deckPile(deck(pokemon("other"), charmeleon))
                .build();

        effect.apply(gameWith(player), EffectContext.none());

        assertThat(active.getCard().getId()).as("ahora es Charmeleon").isEqualTo("xy1-18");
        assertThat(active.getDamageCounters()).as("conserva el daño").isEqualTo(3);
        assertThat(active.getAttachedEnergies()).extracting(Card::getId).containsExactly("e1");
        assertThat(active.getConditions()).as("evolucionar quita las condiciones").isEmpty();
        assertThat(active.isEnteredPlayThisTurn()).as("no puede re-evolucionar este turno").isTrue();
        assertThat(player.getDeckPile()).extracting(Card::getId).containsExactly("other");
        assertThat(shuffled[0]).isTrue();
    }

    @Test
    @DisplayName("xy1-116 — sin Evolución compatible en el mazo: no evoluciona pero igual baraja")
    void apply_doesNotEvolve_whenNoMatchingEvolution() {
        CardInPlay active = CardInPlay.builder()
                .card(Card.builder().id("xy1-21").name("Charmander").type(CardType.POKEMON_BASICO).build())
                .build();
        // An evolution of a different Pokémon must not match.
        Card ivysaur = Card.builder()
                .id("xy1-2").name("Ivysaur").type(CardType.POKEMON_FASE_1)
                .evolvesFrom("Bulbasaur").build();
        PlayerState player = PlayerState.builder()
                .activePokemon(active)
                .deckPile(deck(ivysaur))
                .build();

        effect.apply(gameWith(player), EffectContext.none());

        assertThat(active.getCard().getId()).as("sigue siendo Charmander").isEqualTo("xy1-21");
        assertThat(player.getDeckPile()).extracting(Card::getId).containsExactly("xy1-2");
        assertThat(shuffled[0]).as("igual baraja, como indica la carta").isTrue();
    }

    // ----- helpers -----

    private GameState gameWith(PlayerState current) {
        Map<Player, PlayerState> players = new EnumMap<>(Player.class);
        players.put(Player.ONE, current);
        return GameState.builder().players(players).currentPlayer(Player.ONE).build();
    }

    private static Card energy(String id) {
        return Card.builder().id(id).type(CardType.ENERGIA_BASICA).build();
    }

    private static Card pokemon(String id) {
        return Card.builder().id(id).name(id).type(CardType.POKEMON_BASICO).build();
    }

    private static Deque<Card> deck(Card... cards) {
        return new ArrayDeque<>(List.of(cards));
    }
}
