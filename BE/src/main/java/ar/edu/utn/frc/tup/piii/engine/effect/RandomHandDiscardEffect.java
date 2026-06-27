package ar.edu.utn.frc.tup.piii.engine.effect;

import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import ar.edu.utn.frc.tup.piii.engine.status.CoinFlipper;
import java.util.List;
import java.util.Random;

/**
 * Cat. C interactive effect (#464): flip {@code coinCount} coins; for each
 * heads, discard a random card from the opponent's hand. No player input is
 * required — the engine picks the card at random.
 *
 * <p>Used by Chesnaught-EX "Vine Lasso" (3 coins).</p>
 */
public class RandomHandDiscardEffect implements AttackEffectStrategy {

    private final int coinCount;
    private final CoinFlipper coinFlipper;
    private final Random rng;

    public RandomHandDiscardEffect(int coinCount, CoinFlipper coinFlipper) {
        this(coinCount, coinFlipper, new Random());
    }

    RandomHandDiscardEffect(int coinCount, CoinFlipper coinFlipper, Random rng) {
        this.coinCount = coinCount;
        this.coinFlipper = coinFlipper;
        this.rng = rng;
    }

    @Override
    public void applyPostDamage(AttackContext ctx) {
        PlayerState defenderSide = ctx.getDefenderSide();
        if (defenderSide == null) {
            return;
        }
        int heads = 0;
        for (int i = 0; i < coinCount; i++) {
            if (coinFlipper.flip()) {
                heads++;
            }
        }
        List<Card> hand = defenderSide.getHand();
        for (int i = 0; i < heads && !hand.isEmpty(); i++) {
            int idx = rng.nextInt(hand.size());
            Card discarded = hand.remove(idx);
            defenderSide.getDiscardPile().add(discarded);
        }
    }
}
