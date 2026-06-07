package ar.edu.utn.frc.tup.piii.engine.damage;

import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Attack;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;

/**
 * Default {@link DamageCalculator} (RF-01c).
 *
 * <p>Thin boundary: it reads the active attacker (current player's Active) and
 * the defender (opponent's Active) from the {@link GameState} and delegates the
 * seven-step resolution to an {@link AttackPipeline} (DIP). It holds no damage
 * rules of its own.</p>
 */
public class DefaultDamageCalculator implements DamageCalculator {

    private final AttackPipeline pipeline;

    public DefaultDamageCalculator(AttackPipeline pipeline) {
        this.pipeline = pipeline;
    }

    @Override
    public int compute(GameState state, Attack attack) {
        Player attacker = state.getCurrentPlayer();
        CardInPlay active = activePokemon(state, attacker);
        CardInPlay defender = activePokemon(state, attacker.opponent());
        return pipeline.resolve(active, defender, attack);
    }

    private static CardInPlay activePokemon(GameState state, Player player) {
        PlayerState playerState = state.getPlayers().get(player);
        return playerState == null ? null : playerState.getActivePokemon();
    }
}
