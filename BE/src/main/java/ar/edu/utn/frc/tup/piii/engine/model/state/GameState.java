package ar.edu.utn.frc.tup.piii.engine.model.state;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Aggregate root of a match's runtime state — the single object every engine
 * component reads from and mutates (RuleValidator, TurnManager, DamageCalculator,
 * StatusEffectManager, VictoryConditionChecker).
 *
 * <p>This Fase A skeleton holds only the turn-level fields. The per-player board
 * (Active, Bench, Hand, DeckPile, DiscardPile, PrizeCards), turn flags and the
 * action log are added in the engine implementation issues, per docs/roadmap.md
 * and the persistence shape in RF-05.</p>
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GameState {

    /** Current lifecycle state of the match (RF-03). */
    private MatchState matchState;

    /** Current phase within the active player's turn (RF-01b). */
    private TurnPhase currentPhase;

    /** Player whose turn it currently is. */
    private Player currentPlayer;

    /** Player who took the first turn; relevant to the turn-1 exceptions (RF-01b). */
    private Player startingPlayer;

    /** 1-based turn counter, incremented when the turn passes to the next player. */
    private int turnNumber;
}
