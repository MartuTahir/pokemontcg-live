package ar.edu.utn.frc.tup.piii.engine.knockout;

import static org.assertj.core.api.Assertions.assertThat;

import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.MatchState;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import ar.edu.utn.frc.tup.piii.engine.model.state.TurnPhase;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Exercises the KO aftermath of RF-01d/RF-01f: discard, the opponent's prize, and
 * the pending Active-replacement report. Each test starts from a clean board and
 * triggers exactly one situation so the asserted outcome is unambiguous.
 */
class DefaultKnockoutResolverTest {

    private KnockoutResolver resolver;

    @BeforeEach
    void setUp() {
        resolver = new DefaultKnockoutResolver();
    }

    @Test
    @DisplayName("RF-01d/#409 — Activo KO: descarta, marca premio elegible y reemplazo pendiente (sin auto-tomar)")
    void resolve_knockedOutActive_discardsTakesPrizeAndAwaitsReplacement() {
        PlayerState one = healthyPlayer();
        one.setActivePokemon(knockedOut("xy1-10", 60));
        one.setBench(new ArrayList<>(List.of(alive("xy1-11", 70)))); // tiene de dónde reemplazar
        PlayerState two = healthyPlayer();
        two.setPrizeCards(new ArrayList<>(List.of(card("prize-a"), card("prize-b"))));
        two.setHand(new ArrayList<>());
        GameState state = gameWith(one, two);

        KnockoutOutcome outcome = resolver.resolve(state);

        assertThat(one.getActivePokemon()).isNull();
        assertThat(one.getDiscardPile()).extracting(Card::getId).contains("xy1-10");
        // #409 — el resolver YA NO mueve la carta de premio; solo reporta que
        // hay una disponible. El movimiento real lo dispara TakePrizeAction.
        assertThat(two.getPrizeCards())
                .as("#409: el resolver no debe mover la carta de premio a la mano")
                .hasSize(2);
        assertThat(two.getHand())
                .as("#409: la mano del atacante no se toca hasta TakePrizeAction")
                .isEmpty();
        assertThat(outcome.isAwaitingReplacement(Player.ONE)).isTrue();
        assertThat(outcome.knockouts()).singleElement()
                .satisfies(ko -> {
                    assertThat(ko.owner()).isEqualTo(Player.ONE);
                    assertThat(ko.fromActive()).isTrue();
                    // prizeTaken ahora significa "premio elegible para el rival": true porque TWO tiene premios.
                    assertThat(ko.prizeTaken()).isTrue();
                });
    }

    @Test
    @DisplayName("RF-01f — Activo KO sin Banca: NO queda pendiente de reemplazo (habilita victoria por KO total)")
    void resolve_knockedOutActiveWithEmptyBench_doesNotAwaitReplacement() {
        PlayerState one = healthyPlayer();
        one.setActivePokemon(knockedOut("xy1-10", 60));
        one.setBench(new ArrayList<>()); // sin reemplazo posible
        GameState state = gameWith(one, healthyPlayer());

        KnockoutOutcome outcome = resolver.resolve(state);

        assertThat(one.getActivePokemon()).isNull();
        assertThat(outcome.isAwaitingReplacement(Player.ONE)).isFalse();
    }

    @Test
    @DisplayName("RF-01d — Pokémon de Banca KO: se descarta y se quita de la Banca, sin pedir reemplazo")
    void resolve_knockedOutBenched_discardsAndRemovesFromBench() {
        PlayerState one = healthyPlayer();
        one.setBench(new ArrayList<>(List.of(knockedOut("xy1-20", 50), alive("xy1-21", 80))));
        GameState state = gameWith(one, healthyPlayer());

        KnockoutOutcome outcome = resolver.resolve(state);

        assertThat(one.getBench())
                .extracting(cp -> cp == null ? null : cp.getCard().getId())
                .containsExactly(null, "xy1-21");
        assertThat(one.getDiscardPile()).extracting(Card::getId).contains("xy1-20");
        assertThat(outcome.isAwaitingReplacement(Player.ONE)).isFalse();
        assertThat(outcome.knockouts()).singleElement()
                .satisfies(ko -> assertThat(ko.fromActive()).isFalse());
    }

    @Test
    @DisplayName("RF-01d — descarta el Pokémon junto con sus Energías y su Herramienta")
    void resolve_discardsAttachedEnergiesAndTool() {
        CardInPlay active = knockedOut("xy1-10", 60);
        active.setAttachedEnergies(new ArrayList<>(List.of(card("energy-1"), card("energy-2"))));
        active.setAttachedTool(card("tool-1"));
        PlayerState one = healthyPlayer();
        one.setActivePokemon(active);
        GameState state = gameWith(one, healthyPlayer());

        resolver.resolve(state);

        assertThat(one.getDiscardPile()).extracting(Card::getId)
                .contains("xy1-10", "energy-1", "energy-2", "tool-1");
    }

    @Test
    @DisplayName("RF-01f/#409 — el premio queda elegible para el rival incluso si el KO fue autoinfligido")
    void resolve_prizeGoesToOpponent_evenForSelfInflictedKnockout() {
        PlayerState one = healthyPlayer();
        one.setActivePokemon(knockedOut("xy1-10", 60)); // se debilita solo (p.ej. por Veneno)
        PlayerState two = healthyPlayer();
        two.setPrizeCards(new ArrayList<>(List.of(card("prize-a"))));
        two.setHand(new ArrayList<>());
        GameState state = gameWith(one, two);

        KnockoutOutcome outcome = resolver.resolve(state);

        // #409 — el premio sigue disponible para el rival, pero el resolver no
        // lo mueve a la mano. La carta solo se mueve cuando el rival despacha
        // TakePrizeAction durante AWAIT_PRIZE_SELECTION.
        assertThat(two.getPrizeCards())
                .as("#409: el premio NO se autodescarta de la pila")
                .extracting(Card::getId).containsExactly("prize-a");
        assertThat(two.getHand()).isEmpty();
        assertThat(outcome.knockouts()).singleElement()
                .satisfies(ko -> assertThat(ko.prizeTaken())
                        .as("el premio queda elegible para el rival")
                        .isTrue());
    }

    @Test
    @DisplayName("RF-01f — sin Premios para tomar, el KO se resuelve igual pero prizeTaken = false")
    void resolve_noPrizesLeft_marksPrizeNotTaken() {
        PlayerState one = healthyPlayer();
        one.setActivePokemon(knockedOut("xy1-10", 60));
        PlayerState two = healthyPlayer();
        two.setPrizeCards(new ArrayList<>()); // rival sin Premios
        GameState state = gameWith(one, two);

        KnockoutOutcome outcome = resolver.resolve(state);

        assertThat(outcome.knockouts()).singleElement()
                .satisfies(ko -> assertThat(ko.prizeTaken()).isFalse());
    }

    @Test
    @DisplayName("RF-01f/#409 — KO simultáneos: ambos rivales tienen premio elegible (sin auto-tomar)")
    void resolve_simultaneousKnockouts_bothOpponentsTakePrize() {
        PlayerState one = healthyPlayer();
        one.setActivePokemon(knockedOut("xy1-10", 60));
        one.setPrizeCards(new ArrayList<>(List.of(card("one-prize"))));
        one.setHand(new ArrayList<>());
        PlayerState two = healthyPlayer();
        two.setActivePokemon(knockedOut("xy1-30", 60));
        two.setPrizeCards(new ArrayList<>(List.of(card("two-prize"))));
        two.setHand(new ArrayList<>());
        GameState state = gameWith(one, two);

        KnockoutOutcome outcome = resolver.resolve(state);

        assertThat(outcome.knockouts()).hasSize(2);
        // #409 — el resolver no mueve las cartas; los dos premios siguen en la
        // pila hasta que cada atacante despache TakePrizeAction.
        assertThat(one.getPrizeCards()).hasSize(1);
        assertThat(two.getPrizeCards()).hasSize(1);
        assertThat(outcome.knockouts()).allSatisfy(ko ->
                assertThat(ko.prizeTaken())
                        .as("ambos premios elegibles")
                        .isTrue());
    }

    @Test
    @DisplayName("RF-01d — sin Pokémon debilitados: outcome vacío y nada cambia")
    void resolve_noKnockouts_returnsEmptyOutcome() {
        PlayerState one = healthyPlayer();
        one.setActivePokemon(alive("xy1-10", 60)); // daño por debajo del HP
        GameState state = gameWith(one, healthyPlayer());

        KnockoutOutcome outcome = resolver.resolve(state);

        assertThat(outcome.hasKnockouts()).isFalse();
        assertThat(outcome.awaitingActiveReplacement()).isEmpty();
        assertThat(one.getActivePokemon()).isNotNull();
    }

    @Test
    @DisplayName("RF-01d — una carta sin HP (no-Pokémon) nunca se considera KO")
    void resolve_cardWithoutHp_isNeverKnockedOut() {
        CardInPlay noHp = CardInPlay.builder()
                .card(Card.builder().id("trainer-1").build()) // hp == null
                .damageCounters(99)
                .attachedEnergies(new ArrayList<>())
                .build();
        PlayerState one = healthyPlayer();
        one.setActivePokemon(noHp);
        GameState state = gameWith(one, healthyPlayer());

        KnockoutOutcome outcome = resolver.resolve(state);

        assertThat(outcome.hasKnockouts()).isFalse();
        assertThat(one.getActivePokemon()).isNotNull();
    }

    // ----- helpers -----

    /** A Pokémon with exactly enough damage counters to reach its HP (RF-01d). */
    private CardInPlay knockedOut(String id, int hp) {
        return CardInPlay.builder()
                .card(Card.builder().id(id).hp(hp).build())
                .damageCounters(hp / 10)
                .attachedEnergies(new ArrayList<>())
                .build();
    }

    /** A Pokémon one counter short of being Knocked Out. */
    private CardInPlay alive(String id, int hp) {
        return CardInPlay.builder()
                .card(Card.builder().id(id).hp(hp).build())
                .damageCounters((hp / 10) - 1)
                .attachedEnergies(new ArrayList<>())
                .build();
    }

    private PlayerState healthyPlayer() {
        return PlayerState.builder()
                .activePokemon(alive("xy1-1", 60))
                .bench(new ArrayList<>())
                .hand(new ArrayList<>())
                .prizeCards(new ArrayList<>(List.of(card("xy1-2"))))
                .deckPile(new ArrayDeque<>(List.of(card("xy1-3"))))
                .discardPile(new ArrayList<>())
                .build();
    }

    private GameState gameWith(PlayerState one, PlayerState two) {
        Map<Player, PlayerState> players = new EnumMap<>(Player.class);
        players.put(Player.ONE, one);
        players.put(Player.TWO, two);
        return GameState.builder()
                .players(players)
                .matchState(MatchState.ACTIVE)
                .currentPhase(TurnPhase.BETWEEN_TURNS)
                .currentPlayer(Player.ONE)
                .startingPlayer(Player.ONE)
                .turnNumber(3)
                .build();
    }

    private Card card(String id) {
        return Card.builder().id(id).build();
    }
}
