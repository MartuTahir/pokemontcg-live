package ar.edu.utn.frc.tup.piii.engine;

import ar.edu.utn.frc.tup.piii.engine.effect.DeckShuffler;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.MatchState;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;

/**
 * Resets a {@link GameState} for a Sudden Death replay round (RF-SD).
 *
 * <p>Pure POJO — no Spring annotations. Wired by {@code GameEngineConfig}.</p>
 *
 * <p>Logic per player:
 * <ol>
 *   <li>Collect active Pokémon card + attached energies + tool → deck</li>
 *   <li>Collect each benched Pokémon card + attachments → deck</li>
 *   <li>Collect prize cards → deck</li>
 *   <li>Collect hand → deck</li>
 *   <li>Discard pile stays untouched (game-rules.md §RF-SD only lists cards "en juego"; discards intentionally kept)</li>
 *   <li>Shuffle deck via {@link DeckShuffler}</li>
 *   <li>Draw 1 card from top as the single prize card</li>
 *   <li>Reset per-turn flags</li>
 * </ol>
 *
 * <p>Then on the {@link GameState} itself: revert to {@link MatchState#SETUP} and
 * clear all turn-level and setup-phase fields.</p>
 */
public class SuddenDeathBoardResetter {

    private final DeckShuffler deckShuffler;

    public SuddenDeathBoardResetter(DeckShuffler deckShuffler) {
        this.deckShuffler = deckShuffler;
    }

    /**
     * Resets {@code state} in place for a Sudden Death replay round.
     *
     * @param state the live game state to reset; mutated in place
     */
    public void reset(GameState state) {
        for (Player player : Player.values()) {
            PlayerState ps = state.getPlayers().get(player);
            if (ps == null) {
                continue;
            }
            resetPlayer(ps);
        }

        state.setMatchState(MatchState.SETUP);
        state.setCurrentPhase(null);
        state.setCurrentPlayer(null);
        state.setTurnNumber(0);
        state.getPendingPromotions().clear();
        state.setPendingPrizeSelections(0);
        state.setSharedField(null);
        state.setSetupPhase(null);
        state.setCoinFlipChooser(null);
        state.setCoinFlipWinner(null);
        state.getSetupMulligans().clear();
        state.getSetupMulliganBonusChoices().clear();
    }

    private void resetPlayer(PlayerState ps) {
        CardInPlay active = ps.getActivePokemon();
        if (active != null) {
            ps.getDeckPile().add(active.getCard());
            ps.getDeckPile().addAll(active.getAttachedEnergies());
            Card tool = active.getAttachedTool();
            if (tool != null) {
                ps.getDeckPile().add(tool);
            }
            ps.setActivePokemon(null);
        }

        for (CardInPlay benched : ps.getBench()) {
            if (benched == null) {
                continue;
            }
            ps.getDeckPile().add(benched.getCard());
            ps.getDeckPile().addAll(benched.getAttachedEnergies());
            Card tool = benched.getAttachedTool();
            if (tool != null) {
                ps.getDeckPile().add(tool);
            }
        }
        ps.getBench().clear();

        ps.getDeckPile().addAll(ps.getPrizeCards());
        ps.getPrizeCards().clear();

        ps.getDeckPile().addAll(ps.getHand());
        ps.getHand().clear();

        deckShuffler.shuffle(ps.getDeckPile());

        if (!ps.getDeckPile().isEmpty()) {
            ps.getPrizeCards().add(ps.getDeckPile().poll());
        }

        ps.setEnergyAttachedThisTurn(false);
        ps.setRetreatedThisTurn(false);
        ps.setSupporterPlayedThisTurn(false);
        ps.setStadiumPlayedThisTurn(false);
        ps.setSetupConfirmed(false);
    }
}
