package ar.edu.utn.frc.tup.piii.engine.turn;

import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.MatchState;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import ar.edu.utn.frc.tup.piii.engine.model.state.TurnPhase;

/**
 * BETWEEN_TURNS phase (RF-01b entre turnos): processes the special conditions in
 * the RF-01e order, resolves any Pokémon Knocked Out by that damage (RF-01d), and
 * asks the {@link ar.edu.utn.frc.tup.piii.engine.victory.VictoryConditionChecker}
 * whether the match has ended (RF-01f), in that fixed order.
 *
 * <p>Scope note: Knock Out here only clears the Active spot and discards the card
 * so the victory check sees the board correctly. Taking a prize on KO and forcing
 * a replacement from the Bench are board transitions outside #63 and are wired by
 * the KO/replacement flow (follow-up issue).</p>
 */
final class BetweenTurnsState implements TurnState {

    static final BetweenTurnsState INSTANCE = new BetweenTurnsState();

    /** Each damage counter equals 10 HP (RF-01c/RF-01d). */
    private static final int HP_PER_COUNTER = 10;

    private BetweenTurnsState() {
    }

    @Override
    public TurnPhase phase() {
        return TurnPhase.BETWEEN_TURNS;
    }

    @Override
    public void onEnter(GameState state, TurnContext context) {
        context.statusEffectManager().processBetweenTurns(state);
        resolveKnockOuts(state);
        context.victoryConditionChecker().check(state)
                .ifPresent(result -> state.setMatchState(MatchState.FINISHED));
    }

    @Override
    public TurnState next() {
        throw new IllegalStateException(
                "BETWEEN_TURNS hands the turn to the opponent; it has no advancePhase transition");
    }

    /** Discards every Active Pokémon Knocked Out by the between-turns damage. */
    private void resolveKnockOuts(GameState state) {
        for (PlayerState player : state.getPlayers().values()) {
            CardInPlay active = player.getActivePokemon();
            if (active != null && isKnockedOut(active)) {
                player.getDiscardPile().add(active.getCard());
                player.setActivePokemon(null);
            }
        }
    }

    /** A Pokémon is Knocked Out when its damage counters reach its printed HP (RF-01d). */
    private boolean isKnockedOut(CardInPlay pokemon) {
        Integer hp = pokemon.getCard() != null ? pokemon.getCard().getHp() : null;
        return hp != null && pokemon.getDamageCounters() * HP_PER_COUNTER >= hp;
    }
}
