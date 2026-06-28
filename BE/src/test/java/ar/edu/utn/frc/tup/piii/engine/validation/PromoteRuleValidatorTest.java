package ar.edu.utn.frc.tup.piii.engine.validation;

import static org.assertj.core.api.Assertions.assertThat;

import ar.edu.utn.frc.tup.piii.engine.action.PromoteAction;
import ar.edu.utn.frc.tup.piii.engine.action.ValidationResult;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.CardType;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.MatchState;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import ar.edu.utn.frc.tup.piii.engine.model.state.TurnPhase;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * Cubre la capa de recurso/tablero de {@link PromoteRuleValidator} (RF-01d /
 * #407, cobertura #543): que el actor tenga tablero, que el índice de banca
 * elegido sea válido y apunte a un slot ocupado por un Pokémon real.
 *
 * <p>El gateo de fase ({@code AWAIT_REPLACEMENT}) y "el actor debe una
 * promoción" pertenecen a la capa de turno/fase de {@code DefaultRuleValidator}
 * y NO son responsabilidad de este validador, por lo que el baseline usa un
 * estado {@code game()} plano y rompe exactamente una cosa por test.</p>
 */
class PromoteRuleValidatorTest {

    private PromoteRuleValidator validator;

    @BeforeEach
    void setUp() {
        validator = new PromoteRuleValidator();
    }

    @Nested
    @DisplayName("RF-01d / #543 — capa de recurso/tablero")
    class ResourceBoard {

        @Test
        @DisplayName("RF-01d — sin PlayerState del actor → inválida")
        void actorHasNoPlayerState_isInvalid() {
            GameState state = gameMissingPlayerTwo(Player.ONE);

            ValidationResult result =
                    validator.validate(state, new PromoteAction(Player.TWO, 0));

            assertThat(result.valid()).isFalse();
            assertThat(result.errorMessage()).contains("No se encontró el tablero del jugador");
        }

        @Test
        @DisplayName("RF-01d — índice de banca negativo → inválida")
        void benchIndexNegative_isInvalid() {
            GameState state = game(TurnPhase.AWAIT_REPLACEMENT, Player.ONE, Player.ONE, 3);
            List<CardInPlay> bench = new ArrayList<>();
            bench.add(settledActive());
            playerStateOf(state, Player.ONE).setBench(bench);

            ValidationResult result =
                    validator.validate(state, new PromoteAction(Player.ONE, -1));

            assertThat(result.valid()).isFalse();
            assertThat(result.errorMessage()).contains("Índice de banca inválido");
        }

        @Test
        @DisplayName("RF-01d — índice de banca fuera de rango → inválida")
        void benchIndexOutOfRange_isInvalid() {
            GameState state = game(TurnPhase.AWAIT_REPLACEMENT, Player.ONE, Player.ONE, 3);
            List<CardInPlay> bench = new ArrayList<>();
            bench.add(settledActive());
            playerStateOf(state, Player.ONE).setBench(bench);

            ValidationResult result =
                    validator.validate(state, new PromoteAction(Player.ONE, 3));

            assertThat(result.valid()).isFalse();
            assertThat(result.errorMessage()).contains("Índice de banca inválido");
        }

        @Test
        @DisplayName("RF-01d — slot de banca vacío (null) → inválida")
        void benchSlotIsNull_isInvalid() {
            GameState state = game(TurnPhase.AWAIT_REPLACEMENT, Player.ONE, Player.ONE, 3);
            List<CardInPlay> bench = new ArrayList<>();
            bench.add(null);
            playerStateOf(state, Player.ONE).setBench(bench);

            ValidationResult result =
                    validator.validate(state, new PromoteAction(Player.ONE, 0));

            assertThat(result.valid()).isFalse();
            assertThat(result.errorMessage()).contains("slot de la banca está vacío");
        }

        @Test
        @DisplayName("RF-01d — promoción de un Pokémon real en la banca → válida")
        void promoteRealBenchPokemon_isValid() {
            GameState state = game(TurnPhase.AWAIT_REPLACEMENT, Player.ONE, Player.ONE, 3);
            playerStateOf(state, Player.ONE).setBench(new ArrayList<>(List.of(settledActive())));

            ValidationResult result =
                    validator.validate(state, new PromoteAction(Player.ONE, 0));

            assertThat(result.valid()).isTrue();
            assertThat(result.errorMessage()).isNull();
        }
    }

    // ====================================================================
    // Helpers
    // ====================================================================

    private static GameState game(TurnPhase phase, Player current, Player starting, int turnNumber) {
        Map<Player, PlayerState> players = new EnumMap<>(Player.class);
        players.put(Player.ONE, PlayerState.builder().build());
        players.put(Player.TWO, PlayerState.builder().build());
        return GameState.builder()
                .matchState(MatchState.ACTIVE)
                .currentPhase(phase)
                .currentPlayer(current)
                .startingPlayer(starting)
                .turnNumber(turnNumber)
                .players(players)
                .build();
    }

    private static GameState gameMissingPlayerTwo(Player current) {
        Map<Player, PlayerState> players = new EnumMap<>(Player.class);
        players.put(Player.ONE, PlayerState.builder().build());
        return GameState.builder()
                .matchState(MatchState.ACTIVE)
                .currentPhase(TurnPhase.AWAIT_REPLACEMENT)
                .currentPlayer(current)
                .startingPlayer(current)
                .turnNumber(3)
                .players(players)
                .build();
    }

    private static CardInPlay settledActive() {
        CardInPlay c = CardInPlay.builder()
                .card(Card.builder().id("pikachu").name("pikachu").type(CardType.POKEMON_BASICO).hp(60).build())
                .attachedEnergies(new ArrayList<>())
                .conditions(new ArrayList<>())
                .build();
        c.setEnteredPlayThisTurn(false);
        return c;
    }

    private static PlayerState playerStateOf(GameState state, Player p) {
        return state.getPlayers().get(p);
    }
}
