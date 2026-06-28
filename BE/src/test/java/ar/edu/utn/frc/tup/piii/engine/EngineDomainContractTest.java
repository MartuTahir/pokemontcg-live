package ar.edu.utn.frc.tup.piii.engine;

import static org.assertj.core.api.Assertions.assertThat;

import ar.edu.utn.frc.tup.piii.engine.action.PlayerAction;
import ar.edu.utn.frc.tup.piii.engine.action.ValidationResult;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEventType;
import ar.edu.utn.frc.tup.piii.engine.model.state.MatchState;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.model.state.TurnPhase;
import ar.edu.utn.frc.tup.piii.engine.model.status.StatusCondition;
import ar.edu.utn.frc.tup.piii.engine.victory.VictoryReason;
import ar.edu.utn.frc.tup.piii.engine.victory.VictoryResult;
import org.junit.jupiter.api.Test;

/**
 * Locks the engine domain contract: the constants and factories declared by the
 * skeleton interfaces are the vocabulary the rest of the engine (and the
 * persistence/transport layers) speak. If anyone renames, removes or reorders
 * one of these, the test fails and the contract breakage is caught before it
 * silently propagates to controllers, DTOs or DB columns.
 */
class EngineDomainContractTest {

    @Test
    void validationResult_factories_buildExpectedValues() {
        ValidationResult ok = ValidationResult.ok();
        assertThat(ok.valid()).isTrue();
        assertThat(ok.errorMessage()).isNull();

        ValidationResult invalid = ValidationResult.invalid("falta energía");
        assertThat(invalid.valid()).isFalse();
        assertThat(invalid.errorMessage()).isEqualTo("falta energía");
    }

    @Test
    void victoryResult_record_exposesWinnerAndReason() {
        VictoryResult result = new VictoryResult(Player.ONE, VictoryReason.PRIZES_DEPLETED);
        assertThat(result.winner()).isEqualTo(Player.ONE);
        assertThat(result.reason()).isEqualTo(VictoryReason.PRIZES_DEPLETED);

        VictoryResult tieBreak = new VictoryResult(null, VictoryReason.SUDDEN_DEATH);
        assertThat(tieBreak.winner()).isNull();
    }

    @Test
    void player_opponent_isInvolutive() {
        assertThat(Player.ONE.opponent()).isEqualTo(Player.TWO);
        assertThat(Player.TWO.opponent()).isEqualTo(Player.ONE);
        assertThat(Player.ONE.opponent().opponent()).isEqualTo(Player.ONE);
    }

    @Test
    void matchState_declaresAllLifecycleStages_RF03() {
        assertThat(MatchState.values())
                .containsExactly(MatchState.WAITING, MatchState.SETUP,
                        MatchState.ACTIVE, MatchState.FINISHED);
    }

    @Test
    void turnPhase_declaresPhasesInStrictOrder_RF01b() {
        // AWAIT_REPLACEMENT (#407), AWAIT_PRIZE_SELECTION (#409) y AWAIT_FORCED_SWITCH (#464)
        // viven fuera del orden lineal DRAW→MAIN→ATTACK→BETWEEN_TURNS — son pausas
        // insertadas en el flujo. Las lockeamos al final.
        assertThat(TurnPhase.values())
                .containsExactly(TurnPhase.DRAW, TurnPhase.MAIN,
                        TurnPhase.ATTACK, TurnPhase.BETWEEN_TURNS,
                        TurnPhase.AWAIT_REPLACEMENT,
                        TurnPhase.AWAIT_PRIZE_SELECTION,
                        TurnPhase.AWAIT_FORCED_SWITCH,
                        TurnPhase.AWAIT_DECK_SEARCH);
    }

    @Test
    void statusCondition_declaresFiveConditions_RF01e() {
        assertThat(StatusCondition.values())
                .containsExactlyInAnyOrder(StatusCondition.DORMIDO, StatusCondition.QUEMADO,
                        StatusCondition.CONFUNDIDO, StatusCondition.PARALIZADO,
                        StatusCondition.ENVENENADO);
    }

    @Test
    void victoryReason_declaresThreeWinsAndSuddenDeath_RF01f() {
        assertThat(VictoryReason.values())
                .containsExactlyInAnyOrder(VictoryReason.PRIZES_DEPLETED,
                        VictoryReason.OPPONENT_NO_POKEMON, VictoryReason.DECK_OUT,
                        VictoryReason.SUDDEN_DEATH);
    }

    @Test
    void matchEventType_declaresObservableEvents_RF06() {
        assertThat(MatchEventType.values())
                .containsExactlyInAnyOrder(
                        // RF-01a interactive setup events (#349)
                        MatchEventType.COIN_FLIP_QUESTION,
                        MatchEventType.MULLIGAN_DECLARED, MatchEventType.MULLIGAN_BONUS_DRAWN,
                        MatchEventType.COIN_FLIP_RESOLVED,
                        MatchEventType.CHOOSE_STARTER_QUESTION,
                        MatchEventType.SETUP_PLACEMENT_START,
                        MatchEventType.MATCH_SETUP_COMPLETED,
                        MatchEventType.TURN_STARTED,
                        MatchEventType.ATTACK_RESOLVED, MatchEventType.CONDITION_APPLIED,
                        MatchEventType.CARD_DRAWN,
                        MatchEventType.ABILITY_USED,
                        MatchEventType.HEALED,
                        MatchEventType.KNOCKOUT, MatchEventType.PRIZE_TAKEN,
                        MatchEventType.PLAY_CARD,
                        MatchEventType.ENERGY_ATTACHED,
                        MatchEventType.EFFECT_DAMAGE,
                        MatchEventType.MATCH_FINISHED,
                        MatchEventType.SUDDEN_DEATH_ROUND_START,
                        // #462 — energy discard event from attack effects.
                        MatchEventType.ENERGY_DISCARDED,
                        // #501 PR1 — damage/recoil family broadcast.
                        MatchEventType.BENCH_DAMAGED,
                        MatchEventType.RECOIL_APPLIED,
                        MatchEventType.DAMAGE_COUNTERS_MOVED,
                        // #467-#471 — effect broadcasts added by PR2.
                        MatchEventType.ENERGY_ATTACHED_BY_EFFECT,
                        MatchEventType.ENERGY_MOVED,
                        MatchEventType.TOOL_DISCARDED,
                        MatchEventType.CARDS_DISCARDED_FROM_DECK,
                        MatchEventType.CONDITIONS_REMOVED,
                        MatchEventType.HAND_SHUFFLED_INTO_DECK,
                        // #501 PR3 — modifier / coin-flip / forced-switch / deck-search families.
                        MatchEventType.MODIFIER_INSTALLED,
                        MatchEventType.MODIFIER_EXPIRED,
                        MatchEventType.WEAKNESS_RESISTANCE_CANCELLED,
                        MatchEventType.COIN_FLIP_FOR_EFFECT,
                        MatchEventType.FORCED_SWITCH_RESOLVED,
                        MatchEventType.DECK_SEARCH_RESOLVED,
                        // #506 — passive ability triggered event.
                        MatchEventType.ABILITY_TRIGGERED);
    }

    @Test
    void playerAction_type_alignsWithRF01bActionTable() {
        assertThat(PlayerAction.Type.values())
                .containsExactlyInAnyOrder(PlayerAction.Type.PLACE_BASIC,
                        PlayerAction.Type.EVOLVE, PlayerAction.Type.ATTACH_ENERGY,
                        PlayerAction.Type.PLAY_TRAINER, PlayerAction.Type.USE_ABILITY,
                        PlayerAction.Type.RETREAT, PlayerAction.Type.ATTACK,
                        PlayerAction.Type.END_TURN,
                        // #407 — promoción tras KO.
                        PlayerAction.Type.PROMOTE,
                        // #409 — selección de carta de premio tras KO.
                        PlayerAction.Type.TAKE_PRIZE,
                        // #464 — selección de cartas del mazo tras efecto de búsqueda.
                        PlayerAction.Type.DECK_SEARCH_RESULT);
    }
}
