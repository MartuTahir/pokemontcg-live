package ar.edu.utn.frc.tup.piii.engine.validation;

import ar.edu.utn.frc.tup.piii.engine.action.BoardPosition;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;

/**
 * Board-reading helpers shared by the {@link ActionRuleValidator}s (#199). Pure
 * static lookups against the {@link GameState}; never mutates it (RF-03).
 */
final class ValidatorSupport {

    private ValidatorSupport() {
    }

    static PlayerState playerStateOf(GameState state, Player player) {
        return state.getPlayers().get(player);
    }

    /**
     * "First turn of the player" per RF-01b: the starter's turn 1 AND the
     * non-starter's turn 2 (their first time acting).
     */
    static boolean isFirstTurnOf(GameState state, Player actor) {
        return (state.getTurnNumber() == 1 && actor == state.getStartingPlayer())
                || (state.getTurnNumber() == 2 && actor != state.getStartingPlayer());
    }

    static CardInPlay resolveTarget(PlayerState ps, BoardPosition pos) {
        if (pos == null) {
            return null;
        }
        return switch (pos.slot()) {
            case ACTIVE -> ps.getActivePokemon();
            case BENCH -> {
                int i = pos.benchIndex();
                if (i < 0 || i >= ps.getBench().size()) {
                    yield null;
                }
                yield ps.getBench().get(i);
            }
        };
    }
}
