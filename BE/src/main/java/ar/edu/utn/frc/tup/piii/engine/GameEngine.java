package ar.edu.utn.frc.tup.piii.engine;

import ar.edu.utn.frc.tup.piii.engine.action.PlayerAction;
import ar.edu.utn.frc.tup.piii.engine.action.ValidationResult;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEventListener;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.victory.VictoryResult;
import java.util.Optional;

/**
 * Facade of the Game Engine (RNF-04): a simple internal API that hides the
 * complexity of the rules engine from the rest of the application.
 *
 * <p>The {@code match/} layer (e.g. {@code MatchService}) is the only caller.
 * This type is deliberately free of any Spring REST/WebSocket dependency —
 * the engine stays isolated from the transport (architecture.md, enforced by
 * the ArchUnit test in #22).</p>
 */
public interface GameEngine {

    /**
     * Validates and, if legal, executes a player action against the state.
     *
     * @param state  current match state, mutated in place when the action is applied
     * @param action the action the player is attempting
     * @return the validation outcome; on success the state has been advanced
     */
    ValidationResult play(GameState state, PlayerAction action);

    /**
     * Ends the current turn: between-turns processing and pass to the opponent
     * (RF-01b / RF-01e).
     *
     * @param state current match state, mutated in place
     */
    void endTurn(GameState state);

    /**
     * Checks whether the match has reached an end condition (RF-01f).
     *
     * @param state current match state
     * @return the result if the match ended, otherwise {@link Optional#empty()}
     */
    Optional<VictoryResult> checkVictory(GameState state);

    /**
     * Starts the current player's turn: resets per-turn flags, draws 1 card (or
     * skips on the starting player's first turn per RF-01b), and advances the
     * phase to MAIN. Called after match activation and after each END_TURN.
     *
     * @param state current match state, mutated in place
     */
    void startTurn(GameState state);

    /**
     * Registers a listener for match events (Observer, RF-06).
     *
     * @param listener the observer to notify of future events
     */
    void register(MatchEventListener listener);
}
