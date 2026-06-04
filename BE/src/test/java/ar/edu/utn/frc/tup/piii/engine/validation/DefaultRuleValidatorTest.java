package ar.edu.utn.frc.tup.piii.engine.validation;

import static org.assertj.core.api.Assertions.assertThat;

import ar.edu.utn.frc.tup.piii.engine.action.PlayerAction;
import ar.edu.utn.frc.tup.piii.engine.action.ValidationResult;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.MatchState;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.model.state.TurnPhase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Covers the turn/phase/ownership layer of {@link RuleValidator} (RF-01/RF-03):
 * the rules that depend only on whose turn it is and which phase is active, with
 * no per-action payload. The resource/board rules (bench space, energy/trainer
 * limits, retreat cost, attack blocked by a special condition) live in a separate
 * layer and are covered by their own tests.
 *
 * <p>Each test starts from a "legal" baseline (current player acting in the right
 * phase) and breaks exactly one thing, so the asserted outcome is unambiguous.</p>
 */
class DefaultRuleValidatorTest {

    private RuleValidator validator;

    @BeforeEach
    void setUp() {
        validator = new DefaultRuleValidator();
    }

    @Test
    @DisplayName("RF-01b — acción de MAIN del jugador en turno y en fase MAIN → válida")
    void validate_whenMainActionByCurrentPlayerInMainPhase_isValid() {
        GameState state = game(TurnPhase.MAIN, Player.ONE, Player.ONE, 1);

        ValidationResult result = validator.validate(state, action(Player.ONE, PlayerAction.Type.ATTACH_ENERGY));

        assertThat(result.valid()).isTrue();
        assertThat(result.errorMessage()).isNull();
    }

    @Test
    @DisplayName("RF-03 — acción de un jugador que no está en turno → inválida con mensaje")
    void validate_whenActorIsNotCurrentPlayer_isInvalid() {
        GameState state = game(TurnPhase.MAIN, Player.ONE, Player.ONE, 1);

        ValidationResult result = validator.validate(state, action(Player.TWO, PlayerAction.Type.ATTACH_ENERGY));

        assertThat(result.valid()).isFalse();
        assertThat(result.errorMessage()).isNotBlank();
    }

    @Test
    @DisplayName("RF-01b — acción de MAIN intentada en fase ATTACK → inválida")
    void validate_whenMainActionOutsideMainPhase_isInvalid() {
        GameState state = game(TurnPhase.ATTACK, Player.ONE, Player.ONE, 3);

        ValidationResult result = validator.validate(state, action(Player.ONE, PlayerAction.Type.PLACE_BASIC));

        assertThat(result.valid()).isFalse();
        assertThat(result.errorMessage()).isNotBlank();
    }

    @Test
    @DisplayName("RF-01b — atacar fuera de la fase ATTACK (en MAIN) → inválida")
    void validate_whenAttackOutsideAttackPhase_isInvalid() {
        GameState state = game(TurnPhase.MAIN, Player.ONE, Player.ONE, 3);

        ValidationResult result = validator.validate(state, action(Player.ONE, PlayerAction.Type.ATTACK));

        assertThat(result.valid()).isFalse();
        assertThat(result.errorMessage()).isNotBlank();
    }

    @Test
    @DisplayName("RF-01b — atacar en fase ATTACK en un turno posterior al primero → válida")
    void validate_whenAttackInAttackPhaseAfterFirstTurn_isValid() {
        // Turno 2: juega el jugador que NO empezó, ya puede atacar.
        GameState state = game(TurnPhase.ATTACK, Player.TWO, Player.ONE, 2);

        ValidationResult result = validator.validate(state, action(Player.TWO, PlayerAction.Type.ATTACK));

        assertThat(result.valid()).isTrue();
        assertThat(result.errorMessage()).isNull();
    }

    @Test
    @DisplayName("RF-01b — el jugador que empieza NO puede atacar en su primer turno → inválida")
    void validate_whenStartingPlayerAttacksOnFirstTurn_isInvalid() {
        GameState state = game(TurnPhase.ATTACK, Player.ONE, Player.ONE, 1);

        ValidationResult result = validator.validate(state, action(Player.ONE, PlayerAction.Type.ATTACK));

        assertThat(result.valid()).isFalse();
        assertThat(result.errorMessage()).isNotBlank();
    }

    // --- helpers -----------------------------------------------------------

    private static GameState game(TurnPhase phase, Player current, Player starting, int turnNumber) {
        return GameState.builder()
                .matchState(MatchState.ACTIVE)
                .currentPhase(phase)
                .currentPlayer(current)
                .startingPlayer(starting)
                .turnNumber(turnNumber)
                .build();
    }

    /** Minimal {@link PlayerAction} double: this layer only reads actor() and type(). */
    private static PlayerAction action(Player actor, PlayerAction.Type type) {
        return new PlayerAction() {
            @Override
            public Player actor() {
                return actor;
            }

            @Override
            public PlayerAction.Type type() {
                return type;
            }
        };
    }
}
