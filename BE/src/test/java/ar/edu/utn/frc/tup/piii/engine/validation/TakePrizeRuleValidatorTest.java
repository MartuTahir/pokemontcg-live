package ar.edu.utn.frc.tup.piii.engine.validation;

import static org.assertj.core.api.Assertions.assertThat;

import ar.edu.utn.frc.tup.piii.engine.action.TakePrizeAction;
import ar.edu.utn.frc.tup.piii.engine.action.ValidationResult;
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
import org.junit.jupiter.api.Test;

/**
 * RF-01f / #543 — covers the index-in-range layer of {@link TakePrizeRuleValidator}:
 * the chosen {@code prizeIndex} must point to an existing slot in the actor's
 * Prize pile, and the actor must own a board (PlayerState).
 *
 * <p>Each test starts from a legal baseline (a player with a populated Prize
 * pile claiming a valid index) and breaks exactly one thing, so the asserted
 * outcome is unambiguous.</p>
 */
class TakePrizeRuleValidatorTest {

    private TakePrizeRuleValidator validator;

    @BeforeEach
    void setUp() {
        validator = new TakePrizeRuleValidator();
    }

    @Test
    @DisplayName("RF-01f — actor sin PlayerState en el tablero → inválida")
    void actorHasNoPlayerState_isInvalid() {
        GameState state = game(TurnPhase.AWAIT_PRIZE_SELECTION, Player.ONE, Player.ONE, 3);
        state.getPlayers().remove(Player.ONE);

        ValidationResult result = validator.validate(state, new TakePrizeAction(Player.ONE, 0));

        assertThat(result.valid()).isFalse();
        assertThat(result.errorMessage()).contains("No se encontró el tablero del jugador");
    }

    @Test
    @DisplayName("RF-01f — prizeIndex negativo → inválida")
    void negativePrizeIndex_isInvalid() {
        GameState state = game(TurnPhase.AWAIT_PRIZE_SELECTION, Player.ONE, Player.ONE, 3);
        playerStateOf(state, Player.ONE).setPrizeCards(prizes(6));

        ValidationResult result = validator.validate(state, new TakePrizeAction(Player.ONE, -1));

        assertThat(result.valid()).isFalse();
        assertThat(result.errorMessage()).contains("Índice de premio inválido");
    }

    @Test
    @DisplayName("RF-01f — prizeIndex fuera de rango (>= tamaño de la pila) → inválida")
    void prizeIndexOutOfRange_isInvalid() {
        GameState state = game(TurnPhase.AWAIT_PRIZE_SELECTION, Player.ONE, Player.ONE, 3);
        playerStateOf(state, Player.ONE).setPrizeCards(prizes(1));

        ValidationResult result = validator.validate(state, new TakePrizeAction(Player.ONE, 5));

        assertThat(result.valid()).isFalse();
        assertThat(result.errorMessage()).contains("Índice de premio inválido");
    }

    @Test
    @DisplayName("RF-01f — prizeIndex en el límite superior (size-1) → válida")
    void prizeIndexAtUpperBoundary_isValid() {
        GameState state = game(TurnPhase.AWAIT_PRIZE_SELECTION, Player.ONE, Player.ONE, 3);
        playerStateOf(state, Player.ONE).setPrizeCards(prizes(6));

        ValidationResult result = validator.validate(state, new TakePrizeAction(Player.ONE, 5));

        assertThat(result.valid()).isTrue();
        assertThat(result.errorMessage()).isNull();
    }

    @Test
    @DisplayName("RF-01f — prizeIndex 0 con pila de premios no vacía → válida")
    void prizeIndexZeroWithNonEmptyPile_isValid() {
        GameState state = game(TurnPhase.AWAIT_PRIZE_SELECTION, Player.ONE, Player.ONE, 3);
        playerStateOf(state, Player.ONE).setPrizeCards(prizes(1));

        ValidationResult result = validator.validate(state, new TakePrizeAction(Player.ONE, 0));

        assertThat(result.valid()).isTrue();
        assertThat(result.errorMessage()).isNull();
    }

    // ====================================================================
    // helpers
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

    private static PlayerState playerStateOf(GameState state, Player player) {
        return state.getPlayers().get(player);
    }

    private static List<Card> prizes(int count) {
        List<Card> cards = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            cards.add(Card.builder()
                    .id("prize-" + i)
                    .name("prize-" + i)
                    .type(CardType.POKEMON_BASICO)
                    .hp(60)
                    .build());
        }
        return cards;
    }
}
