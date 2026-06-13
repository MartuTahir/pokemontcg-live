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
