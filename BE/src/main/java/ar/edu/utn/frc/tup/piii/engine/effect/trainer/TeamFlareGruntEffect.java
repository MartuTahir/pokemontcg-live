package ar.edu.utn.frc.tup.piii.engine.effect.trainer;

import ar.edu.utn.frc.tup.piii.engine.effect.EffectContext;
import ar.edu.utn.frc.tup.piii.engine.effect.TrainerEffectStrategy;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import java.util.List;

/**
 * Team Flare Grunt (xy1-129, Partidario): discard an Energy attached to your
 * opponent's Active Pokémon.
 *
 * <p>The target is fixed by the card text — the opponent's Active — so it is read
 * from the {@link GameState}, not the {@link EffectContext}. Best-effort: it
 * discards the first attached Energy. Which Energy is discarded only matters when
 * several are attached; the action layer does not yet carry an Energy-level
 * selection, so the first is taken (a future refinement can let the player pick).
 * With no opponent Active or no Energy attached it is a safe no-op; legality is
 * the {@code RuleValidator}'s concern.</p>
 */
public final class TeamFlareGruntEffect implements TrainerEffectStrategy {

    private static final String CARD_ID = "xy1-129";

    @Override
    public String cardId() {
        return CARD_ID;
    }

    @Override
    public void apply(GameState state, EffectContext context) {
        PlayerState opponent = state.getPlayers().get(state.getCurrentPlayer().opponent());
        if (opponent == null) {
            return;
        }
        CardInPlay active = opponent.getActivePokemon();
        if (active == null) {
            return;
        }
        List<Card> energies = active.getAttachedEnergies();
        if (!energies.isEmpty()) {
            opponent.getDiscardPile().add(energies.remove(0));
        }
    }
}
