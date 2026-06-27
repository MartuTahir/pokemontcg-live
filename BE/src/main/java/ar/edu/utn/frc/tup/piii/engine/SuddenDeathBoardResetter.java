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
 *   <li>Discard pile stays untouched</li>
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
        // 1. Collect active Pokémon + attachments → deck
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

        // 2. Collect bench + attachments → deck, then clear bench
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

        // 3. Collect prize cards → deck, then clear prizes
        ps.getDeckPile().addAll(ps.getPrizeCards());
        ps.getPrizeCards().clear();

        // 4. Collect hand → deck, then clear hand
        ps.getDeckPile().addAll(ps.getHand());
        ps.getHand().clear();

        // 5. Discard pile stays — do NOT touch it

        // 6. Shuffle
        deckShuffler.shuffle(ps.getDeckPile());

        // 7. Draw exactly 1 card as prize (if deck is non-empty)
        if (!ps.getDeckPile().isEmpty()) {
            ps.getPrizeCards().add(ps.getDeckPile().poll());
        }

        // 8. Reset per-turn flags
        ps.setEnergyAttachedThisTurn(false);
        ps.setRetreatedThisTurn(false);
        ps.setSupporterPlayedThisTurn(false);
        ps.setStadiumPlayedThisTurn(false);
        ps.setSetupConfirmed(false);
    }
}
