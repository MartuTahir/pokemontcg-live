package ar.edu.utn.frc.tup.piii.engine.effect.trainer;

import ar.edu.utn.frc.tup.piii.engine.effect.EffectContext;
import ar.edu.utn.frc.tup.piii.engine.effect.TrainerEffectStrategy;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import ar.edu.utn.frc.tup.piii.engine.status.CoinFlipper;

/**
 * Roller Skates (xy1-125, Objeto): flip a coin. If heads, draw 3 cards.
 *
 * <p>Reuses the engine's injectable {@link CoinFlipper} (RNF-04: the flip must be
 * mockeable) instead of creating its own randomness — a scripted double drives
 * the heads/tails branch deterministically under test. On tails it is a no-op; on
 * heads it draws up to 3, stopping early if the deck runs out (deck-out is the
 * VictoryConditionChecker's concern). Needs no selection, so the
 * {@link EffectContext} is unused.</p>
 */
public final class RollerSkatesEffect implements TrainerEffectStrategy {

    private static final String CARD_ID = "xy1-125";
    private static final int CARDS_TO_DRAW = 3;

    private final CoinFlipper coinFlipper;

    public RollerSkatesEffect(CoinFlipper coinFlipper) {
        this.coinFlipper = coinFlipper;
    }

    @Override
    public String cardId() {
        return CARD_ID;
    }

    @Override
    public void apply(GameState state, EffectContext context) {
        if (!coinFlipper.flip()) {
            return; // tails: no effect
        }
        PlayerState player = state.getPlayers().get(state.getCurrentPlayer());
        for (int i = 0; i < CARDS_TO_DRAW; i++) {
            Card drawn = player.getDeckPile().pollFirst();
            if (drawn == null) {
                break;
            }
            player.getHand().add(drawn);
        }
    }
}
