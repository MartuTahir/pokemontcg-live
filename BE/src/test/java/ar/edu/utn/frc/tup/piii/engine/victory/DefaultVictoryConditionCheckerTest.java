package ar.edu.utn.frc.tup.piii.engine.victory;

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
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Exercises the three victory conditions plus sudden death (RF-01f). Each test
 * starts from two "healthy" in-progress boards and breaks exactly one condition,
 * so the asserted outcome is unambiguous.
 */
class DefaultVictoryConditionCheckerTest {

    private VictoryConditionChecker checker;

    @BeforeEach
    void setUp() {
        checker = new DefaultVictoryConditionChecker();
    }

    @Test
    @DisplayName("RF-01f — un jugador toma su última carta de Premio → gana por PRIZES_DEPLETED")
    void check_whenPlayerHasNoPrizesLeft_winsByPrizesDepleted() {
        PlayerState one = healthyPlayer();
        one.setPrizeCards(new ArrayList<>()); // tomó su última carta de Premio

        Optional<VictoryResult> result = checker.check(gameWith(one, healthyPlayer()));

        assertThat(result).isPresent();
        assertThat(result.get().winner()).isEqualTo(Player.ONE);
        assertThat(result.get().reason()).isEqualTo(VictoryReason.PRIZES_DEPLETED);
    }

    @Test
    @DisplayName("RF-01f — el oponente no tiene Pokémon para reemplazar → gana por OPPONENT_NO_POKEMON")
    void check_whenOpponentHasNoPokemonInPlay_winsByKnockout() {
        PlayerState two = healthyPlayer();
        two.setActivePokemon(null);
        two.setBench(new ArrayList<>()); // sin Activo ni Banca

        Optional<VictoryResult> result = checker.check(gameWith(healthyPlayer(), two));

        assertThat(result).isPresent();
        assertThat(result.get().winner()).isEqualTo(Player.ONE);
        assertThat(result.get().reason()).isEqualTo(VictoryReason.OPPONENT_NO_POKEMON);
    }

    @Test
    @DisplayName("RF-01f — el jugador de turno intenta robar con el mazo vacío → pierde por DECK_OUT")
    void check_whenCurrentPlayerDrawsWithEmptyDeck_opponentWinsByDeckOut() {
        PlayerState two = healthyPlayer();
        two.setDeckPile(new ArrayDeque<>()); // mazo vacío

        GameState state = gameWith(healthyPlayer(), two);
        state.setCurrentPlayer(Player.TWO);
        state.setCurrentPhase(TurnPhase.DRAW);
        state.setTurnNumber(4); // no es el primer turno

        Optional<VictoryResult> result = checker.check(state);

        assertThat(result).isPresent();
        assertThat(result.get().winner()).isEqualTo(Player.ONE);
        assertThat(result.get().reason()).isEqualTo(VictoryReason.DECK_OUT);
    }

    @Test
    @DisplayName("RF-01f — ambas condiciones de victoria a la vez → SUDDEN_DEATH sin ganador")
    void check_whenBothConditionsMetSimultaneously_triggersSuddenDeath() {
        // ONE toma su último Premio Y su último Pokémon queda KO sin Banca:
        // ONE gana por Premios, TWO gana por KO total → empate.
        PlayerState one = healthyPlayer();
        one.setPrizeCards(new ArrayList<>());
        one.setActivePokemon(null);
        one.setBench(new ArrayList<>());

        Optional<VictoryResult> result = checker.check(gameWith(one, healthyPlayer()));

        assertThat(result).isPresent();
        assertThat(result.get().reason()).isEqualTo(VictoryReason.SUDDEN_DEATH);
        assertThat(result.get().winner()).isNull();
    }

    @Test
    @DisplayName("RF-01f — ninguna condición cumplida → Optional.empty()")
    void check_whenNoConditionMet_returnsEmpty() {
        Optional<VictoryResult> result = checker.check(gameWith(healthyPlayer(), healthyPlayer()));

        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("RF-01b — el que empieza no roba en su 1er turno: mazo vacío no es DECK_OUT")
    void check_whenStarterFirstTurnWithEmptyDeck_isNotDeckOut() {
        PlayerState one = healthyPlayer();
        one.setDeckPile(new ArrayDeque<>()); // mazo vacío...

        GameState state = gameWith(one, healthyPlayer());
        state.setCurrentPlayer(Player.ONE);
        state.setStartingPlayer(Player.ONE);
        state.setCurrentPhase(TurnPhase.DRAW);
        state.setTurnNumber(1); // ...pero es el 1er turno del que empieza → no roba

        assertThat(checker.check(state)).isEmpty();
    }

    @Test
    @DisplayName("RF-01f — la evaluación es simétrica: TWO también gana por PRIZES_DEPLETED")
    void check_whenPlayerTwoHasNoPrizesLeft_winsByPrizesDepleted() {
        PlayerState two = healthyPlayer();
        two.setPrizeCards(new ArrayList<>());

        Optional<VictoryResult> result = checker.check(gameWith(healthyPlayer(), two));

        assertThat(result).isPresent();
        assertThat(result.get().winner()).isEqualTo(Player.TWO);
        assertThat(result.get().reason()).isEqualTo(VictoryReason.PRIZES_DEPLETED);
    }

    // ----- helpers -----

    /** A realistic in-progress board: Active Pokémon, prizes left and a non-empty deck. */
    private PlayerState healthyPlayer() {
        return PlayerState.builder()
                .activePokemon(CardInPlay.builder().card(card("xy1-1")).build())
                .prizeCards(new ArrayList<>(List.of(card("xy1-2"))))
                .deckPile(new ArrayDeque<>(List.of(card("xy1-3"))))
                .build();
    }

    private GameState gameWith(PlayerState one, PlayerState two) {
        Map<Player, PlayerState> players = new EnumMap<>(Player.class);
        players.put(Player.ONE, one);
        players.put(Player.TWO, two);
        return GameState.builder()
                .players(players)
                .matchState(MatchState.ACTIVE)
                .currentPhase(TurnPhase.MAIN) // fase neutra: DECK_OUT no aplica salvo que el test lo fije
                .currentPlayer(Player.ONE)
                .startingPlayer(Player.ONE)
                .turnNumber(3)
                .build();
    }

    private Card card(String id) {
        return Card.builder().id(id).build();
    }
}
