package ar.edu.utn.frc.tup.piii.engine.turn;

import ar.edu.utn.frc.tup.piii.engine.knockout.KnockoutResolver;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.status.StatusEffectManager;
import ar.edu.utn.frc.tup.piii.engine.victory.VictoryConditionChecker;

/**
 * Collaborators a {@link TurnState} needs while processing a phase, exposed to
 * the states by the {@link DefaultTurnManager} (which plays the <em>context</em>
 * role of the State pattern). Keeping this a narrow interface lets each state be
 * unit-tested with mocked collaborators, and keeps the states from knowing how
 * the manager is wired.
 */
interface TurnContext {

    /** Processes the special conditions between turns (RF-01e). */
    StatusEffectManager statusEffectManager();

    /** Publishes match events for the current turn flow. */
    MatchEventPublisher matchEventPublisher();

    /** Resolves Pokémon Knocked Out by the between-turns damage (RF-01d/RF-01f). */
    KnockoutResolver knockoutResolver();

    /** Signals whether the match has ended after a phase mutates the board (RF-01f). */
    VictoryConditionChecker victoryConditionChecker();
}
