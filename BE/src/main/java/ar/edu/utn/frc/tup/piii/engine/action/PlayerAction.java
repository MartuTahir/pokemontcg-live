package ar.edu.utn.frc.tup.piii.engine.action;

import ar.edu.utn.frc.tup.piii.engine.model.state.Player;

/**
 * An attempt by a player to do something during their turn. Concrete actions
 * (play a card, attach energy, evolve, retreat, attack, end turn) are modelled
 * as implementations in the engine implementation issues.
 *
 * <p>The {@code RuleValidator} approves or rejects a {@code PlayerAction} against
 * the current {@code GameState} before it is executed (RF-01, RF-03: the backend
 * is the single source of truth).</p>
 */
public interface PlayerAction {

    /** Categories of player action, aligned with the RF-01b action table. */
    enum Type {
        PLACE_BASIC,
        EVOLVE,
        ATTACH_ENERGY,
        PLAY_TRAINER,
        USE_ABILITY,
        RETREAT,
        ATTACK,
        END_TURN
    }

    /**
     * @return the player attempting the action
     */
    Player actor();

    /**
     * @return the category of this action
     */
    Type type();
}
