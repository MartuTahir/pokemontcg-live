package ar.edu.utn.frc.tup.piii.engine.turn;

import ar.edu.utn.frc.tup.piii.engine.knockout.KnockoutOutcome;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.MatchState;
import ar.edu.utn.frc.tup.piii.engine.model.state.TurnPhase;
import java.util.EnumSet;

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
        KnockoutOutcome outcome = context.knockoutResolver().resolve(state);
        context.victoryConditionChecker().check(state)
                .ifPresent(result -> state.setMatchState(MatchState.FINISHED));
        // #407 — si el daño de status effects dejó a alguien sin Activo y con
        // banca, pausamos en AWAIT_REPLACEMENT antes de transferir el turno.
        // DefaultTurnManager.endTurn detecta este cambio de fase y no llama a
        // passTurnToOpponent hasta que la promoción se complete.
        if (state.getMatchState() != MatchState.FINISHED
                && !outcome.awaitingActiveReplacement().isEmpty()) {
            state.setPendingPromotions(EnumSet.copyOf(outcome.awaitingActiveReplacement()));
            state.setCurrentPhase(TurnPhase.AWAIT_REPLACEMENT);
        }
    }

    @Override
    public TurnState next() {
        throw new IllegalStateException(
                "BETWEEN_TURNS hands the turn to the opponent; it has no advancePhase transition");
    }
}
