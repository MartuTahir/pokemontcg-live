package ar.edu.utn.frc.tup.piii.engine.validation;

import static org.assertj.core.api.Assertions.assertThat;

import ar.edu.utn.frc.tup.piii.engine.action.PlaceBasicAction;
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
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Targets the index-bound branches and the null-card branch of
 * {@link PlaceBasicRuleValidator} (RF-01a/RF-01b, issue #543) that the routed
 * {@code DefaultRuleValidatorTest} scenarios (card-not-basic / EX / MEGA /
 * bench-full) do not exercise directly.
 *
 * <p>Each test starts from a "legal" baseline and breaks exactly one thing, so
 * the asserted outcome is unambiguous.</p>
 */
class PlaceBasicRuleValidatorTest {

    private PlaceBasicRuleValidator validator;

    @BeforeEach
    void setUp() {
        validator = new PlaceBasicRuleValidator();
    }

    @Test
    @DisplayName("Carta nula → inválida con mensaje sobre Básicos")
    void cardIsNull_isInvalid() {
        GameState state = game();

        ValidationResult result = validator.validate(state, new PlaceBasicAction(Player.ONE, null, 0));

        assertThat(result.valid()).isFalse();
        assertThat(result.errorMessage()).contains("Solo podés colocar Pokémon Básicos");
    }

    @Test
    @DisplayName("benchIndex negativo → inválida con rango 0 a 4")
    void benchIndexNegative_isInvalid() {
        GameState state = game();

        ValidationResult result = validator.validate(state,
                new PlaceBasicAction(Player.ONE, basicPokemon("squirtle"), -1));

        assertThat(result.valid()).isFalse();
        assertThat(result.errorMessage()).contains("benchIndex debe estar entre 0 y 4");
    }

    @Test
    @DisplayName("benchIndex >= BENCH_MAX_SIZE (5) → inválida con rango 0 a 4")
    void benchIndexAtOrAboveMax_isInvalid() {
        GameState state = game();

        ValidationResult result = validator.validate(state,
                new PlaceBasicAction(Player.ONE, basicPokemon("squirtle"), 5));

        assertThat(result.valid()).isFalse();
        assertThat(result.errorMessage()).contains("benchIndex debe estar entre 0 y 4");
    }

    @Test
    @DisplayName("Slot destino ya ocupado (Banca no llena) → inválida")
    void targetSlotAlreadyOccupied_isInvalid() {
        GameState state = game();
        // index 0 ocupado, resto libre → occupied (1) < 5
        List<CardInPlay> bench = new ArrayList<>(Arrays.asList(settledActive(), null, null));
        playerStateOf(state, Player.ONE).setBench(bench);

        ValidationResult result = validator.validate(state,
                new PlaceBasicAction(Player.ONE, basicPokemon("squirtle"), 0));

        assertThat(result.valid()).isFalse();
        assertThat(result.errorMessage()).contains("slot 0 de la Banca ya está ocupado");
    }

    @Test
    @DisplayName("Banca llena (5 ocupados, conteo vía nonNull) → inválida")
    void benchIsFull_isInvalid() {
        GameState state = game();
        List<CardInPlay> bench = new ArrayList<>(List.of(
                settledActive(), settledActive(), settledActive(), settledActive(), settledActive()));
        playerStateOf(state, Player.ONE).setBench(bench);

        ValidationResult result = validator.validate(state,
                new PlaceBasicAction(Player.ONE, basicPokemon("squirtle"), 0));

        assertThat(result.valid()).isFalse();
        assertThat(result.errorMessage()).contains("No queda lugar en tu Banca");
    }

    @Test
    @DisplayName("idx >= bench.size() (Banca vacía, index 3) → existing null → válida")
    void indexBeyondBenchSize_existingIsNull_isValid() {
        GameState state = game();
        playerStateOf(state, Player.ONE).setBench(new ArrayList<>());

        ValidationResult result = validator.validate(state,
                new PlaceBasicAction(Player.ONE, basicPokemon("squirtle"), 3));

        assertThat(result.valid()).isTrue();
        assertThat(result.errorMessage()).isNull();
    }

    @Test
    @DisplayName("Banca vacía + carta Básica en index 0 → válida")
    void emptyBenchBasicAtIndexZero_isValid() {
        GameState state = game();
        playerStateOf(state, Player.ONE).setBench(new ArrayList<>());

        ValidationResult result = validator.validate(state,
                new PlaceBasicAction(Player.ONE, basicPokemon("squirtle"), 0));

        assertThat(result.valid()).isTrue();
        assertThat(result.errorMessage()).isNull();
    }

    // ====================================================================
    // helpers
    // ====================================================================

    private static GameState game() {
        Map<Player, PlayerState> players = new EnumMap<>(Player.class);
        players.put(Player.ONE, PlayerState.builder().build());
        players.put(Player.TWO, PlayerState.builder().build());
        return GameState.builder()
                .matchState(MatchState.ACTIVE)
                .currentPhase(TurnPhase.MAIN)
                .currentPlayer(Player.ONE)
                .startingPlayer(Player.ONE)
                .turnNumber(3)
                .players(players)
                .build();
    }

    private static PlayerState playerStateOf(GameState state, Player player) {
        return state.getPlayers().get(player);
    }

    private static Card basicPokemon(String id) {
        return Card.builder()
                .id(id)
                .name(id)
                .type(CardType.POKEMON_BASICO)
                .hp(60)
                .build();
    }

    private static CardInPlay settledActive() {
        CardInPlay c = CardInPlay.builder()
                .card(basicPokemon("pikachu"))
                .attachedEnergies(new ArrayList<>())
                .conditions(new ArrayList<>())
                .build();
        c.setEnteredPlayThisTurn(false);
        return c;
    }
}
