package ar.edu.utn.frc.tup.piii.engine.turn;

import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.MatchState;
import ar.edu.utn.frc.tup.piii.engine.model.state.TurnPhase;

/**
 * BETWEEN_TURNS phase (RF-01b entre turnos): processes the special conditions in
 * the RF-01e order, resolves any Pokémon Knocked Out by that damage via the
 * {@link ar.edu.utn.frc.tup.piii.engine.knockout.KnockoutResolver} (RF-01d/RF-01f),
 * and asks the {@link ar.edu.utn.frc.tup.piii.engine.victory.VictoryConditionChecker}
 * whether the match has ended (RF-01f), in that fixed order.
 *
 * <p>The KO aftermath (discard, prize, pending Active replacement) lives in the
 * shared resolver, not here — so the between-turns path and the attack path apply
 * the exact same rules.</p>
 */
final class BetweenTurnsState implements TurnState {

    static final BetweenTurnsState INSTANCE = new BetweenTurnsState();

    private BetweenTurnsState() {
    }

    @Override
    public TurnPhase phase() {
        return TurnPhase.BETWEEN_TURNS;
    }

    @Override
    public void onEnter(GameState state, TurnContext context) {
        context.statusEffectManager().processBetweenTurns(state);
        context.knockoutResolver().resolve(state);
        context.victoryConditionChecker().check(state)
                .ifPresent(result -> state.setMatchState(MatchState.FINISHED));
    }

    @Override
    public TurnState next() {
        throw new IllegalStateException(
                "BETWEEN_TURNS hands the turn to the opponent; it has no advancePhase transition");
    }
}
