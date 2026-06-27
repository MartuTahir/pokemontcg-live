package ar.edu.utn.frc.tup.piii.engine.damage;

import ar.edu.utn.frc.tup.piii.engine.action.TargetRef;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Attack;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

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
    public AttackResolution compute(GameState state, Attack attack, List<TargetRef> selectedTargets) {
        Player attackerPlayer = state.getCurrentPlayer();
        CardInPlay active = activePokemon(state, attackerPlayer);
        CardInPlay defender = activePokemon(state, attackerPlayer.opponent());
        List<CardInPlay> attackerBench = bench(state, attackerPlayer);
        List<CardInPlay> oppBench = bench(state, attackerPlayer.opponent());
        Deque<Card> attackerDeck = deck(state, attackerPlayer);
        List<Card> attackerHand = hand(state, attackerPlayer);

        AttackContext ctx = pipeline.resolveContext(
                active, defender, attack, selectedTargets, state.getSharedField(),
                attackerPlayer, attackerBench, oppBench, attackerDeck, attackerHand);

        // An aborted attack deals no damage to the defender; the attacker's
        // self-damage (RF-01c step 2, Confused tails) still applies even then.
        int defenderDamage = ctx.isAborted() ? 0 : ctx.getDamage();
        return new AttackResolution(defenderDamage, ctx.getAdditionalAttackerDamage());
    }

    private static CardInPlay activePokemon(GameState state, Player player) {
        PlayerState playerState = state.getPlayers().get(player);
        return playerState == null ? null : playerState.getActivePokemon();
    }

    private static List<CardInPlay> bench(GameState state, Player player) {
        PlayerState playerState = state.getPlayers().get(player);
        return playerState == null ? List.of() : playerState.getBench();
    }

    private static Deque<Card> deck(GameState state, Player player) {
        PlayerState playerState = state.getPlayers().get(player);
        return playerState == null ? new ArrayDeque<>() : playerState.getDeckPile();
    }

    private static List<Card> hand(GameState state, Player player) {
        PlayerState playerState = state.getPlayers().get(player);
        return playerState == null ? new ArrayList<>() : playerState.getHand();
    }
}
