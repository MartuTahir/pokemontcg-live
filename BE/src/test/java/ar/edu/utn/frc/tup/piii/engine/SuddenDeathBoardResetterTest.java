package ar.edu.utn.frc.tup.piii.engine;

import static org.assertj.core.api.Assertions.assertThat;

import ar.edu.utn.frc.tup.piii.engine.effect.DeckShuffler;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.CardType;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.MatchState;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link SuddenDeathBoardResetter}.
 * Strict TDD — test written FIRST.
 */
class SuddenDeathBoardResetterTest {

    /** No-op shuffler for deterministic deck ordering in tests. */
    private final DeckShuffler noOpShuffler = deck -> {};

    private SuddenDeathBoardResetter resetter;

    private GameState state;
    private PlayerState ps1;
    private PlayerState ps2;

    @BeforeEach
    void setUp() {
        resetter = new SuddenDeathBoardResetter(noOpShuffler);

        // Player ONE: active with 1 energy + 1 tool, 2 bench cards, 6 prizes, 3 hand, 2 discard
        CardInPlay activeOne = CardInPlay.builder()
                .card(card("p1-active"))
                .attachedEnergies(new ArrayList<>(List.of(card("p1-energy"))))
                .attachedTool(card("p1-tool"))
                .build();
        CardInPlay bench1 = CardInPlay.builder().card(card("p1-bench1")).build();
        CardInPlay bench2 = CardInPlay.builder().card(card("p1-bench2")).build();

        ps1 = PlayerState.builder()
                .activePokemon(activeOne)
                .bench(new ArrayList<>(Arrays.asList(bench1, bench2)))
                .prizeCards(new ArrayList<>(List.of(
                        card("p1-prize1"), card("p1-prize2"), card("p1-prize3"),
                        card("p1-prize4"), card("p1-prize5"), card("p1-prize6"))))
                .hand(new ArrayList<>(List.of(card("p1-hand1"), card("p1-hand2"), card("p1-hand3"))))
                .discardPile(new ArrayList<>(List.of(card("p1-discard1"), card("p1-discard2"))))
                .energyAttachedThisTurn(true)
                .retreatedThisTurn(true)
                .supporterPlayedThisTurn(true)
                .stadiumPlayedThisTurn(true)
                .setupConfirmed(true)
                .build();

        // Player TWO: active with 1 energy, 1 bench card, 6 prizes, 2 hand
        CardInPlay activeTwo = CardInPlay.builder()
                .card(card("p2-active"))
                .attachedEnergies(new ArrayList<>(List.of(card("p2-energy"))))
                .build();
        CardInPlay benchTwo = CardInPlay.builder().card(card("p2-bench1")).build();

        ps2 = PlayerState.builder()
                .activePokemon(activeTwo)
                .bench(new ArrayList<>(List.of(benchTwo)))
                .prizeCards(new ArrayList<>(List.of(
                        card("p2-prize1"), card("p2-prize2"), card("p2-prize3"),
                        card("p2-prize4"), card("p2-prize5"), card("p2-prize6"))))
                .hand(new ArrayList<>(List.of(card("p2-hand1"), card("p2-hand2"))))
                .build();

        Map<Player, PlayerState> players = new EnumMap<>(Player.class);
        players.put(Player.ONE, ps1);
        players.put(Player.TWO, ps2);

        state = GameState.builder()
                .players(players)
                .matchState(MatchState.ACTIVE)
                .turnNumber(5)
                .currentPlayer(Player.ONE)
                .pendingPrizeSelections(2)
                .build();
    }

    @Test
    @DisplayName("reset — active pokémon is cleared for both players")
    void reset_clearsActivePokemon() {
        resetter.reset(state);

        assertThat(ps1.getActivePokemon()).isNull();
        assertThat(ps2.getActivePokemon()).isNull();
    }

    @Test
    @DisplayName("reset — bench is cleared for both players")
    void reset_clearsBench() {
        resetter.reset(state);

        assertThat(ps1.getBench()).isEmpty();
        assertThat(ps2.getBench()).isEmpty();
    }

    @Test
    @DisplayName("reset — hand is cleared for both players")
    void reset_clearsHand() {
        resetter.reset(state);

        assertThat(ps1.getHand()).isEmpty();
        assertThat(ps2.getHand()).isEmpty();
    }

    @Test
    @DisplayName("reset — prize cards contain exactly 1 card after reset")
    void reset_prizesHaveExactlyOneCard() {
        resetter.reset(state);

        assertThat(ps1.getPrizeCards()).hasSize(1);
        assertThat(ps2.getPrizeCards()).hasSize(1);
    }

    @Test
    @DisplayName("reset — deck contains 13 cards for player ONE (active+energy+tool + 2 bench + 6 prizes + 3 hand = 14 in, 1 drawn as prize)")
    void reset_ps1DeckHas13Cards() {
        resetter.reset(state);

        // 14 cards go into deck (1 active + 1 energy + 1 tool + 2 bench + 6 prizes + 3 hand)
        // minus 1 drawn as prize → 13 remaining in deck
        assertThat(ps1.getDeckPile()).hasSize(13);
    }

    @Test
    @DisplayName("reset — deck contains correct cards for player ONE (14 in, 1 drawn as prize → 13 remain)")
    void reset_ps1DeckContainsAllExpectedCards() {
        resetter.reset(state);

        // 14 total go in (active + energy + tool + 2 bench + 6 prizes + 3 hand),
        // 1 drawn as prize → 13 remain in deck
        // With no-op shuffler, first card added (p1-active) is drawn as prize
        assertThat(ps1.getDeckPile())
                .hasSize(13)
                .extracting(Card::getId)
                .containsExactlyInAnyOrder(
                        "p1-energy", "p1-tool",
                        "p1-bench1", "p1-bench2",
                        "p1-prize1", "p1-prize2", "p1-prize3", "p1-prize4", "p1-prize5", "p1-prize6",
                        "p1-hand1", "p1-hand2", "p1-hand3");
    }

    @Test
    @DisplayName("reset — discard pile is NOT touched for player ONE")
    void reset_discardPileUntouched_playerOne() {
        resetter.reset(state);

        assertThat(ps1.getDiscardPile())
                .extracting(Card::getId)
                .containsExactlyInAnyOrder("p1-discard1", "p1-discard2");
    }

    @Test
    @DisplayName("reset — per-turn flags are cleared for player ONE")
    void reset_perTurnFlagsCleared_playerOne() {
        resetter.reset(state);

        assertThat(ps1.isEnergyAttachedThisTurn()).isFalse();
        assertThat(ps1.isRetreatedThisTurn()).isFalse();
        assertThat(ps1.isSupporterPlayedThisTurn()).isFalse();
        assertThat(ps1.isStadiumPlayedThisTurn()).isFalse();
        assertThat(ps1.isSetupConfirmed()).isFalse();
    }

    @Test
    @DisplayName("reset — per-turn flags are cleared for player TWO")
    void reset_perTurnFlagsCleared_playerTwo() {
        resetter.reset(state);

        assertThat(ps2.isEnergyAttachedThisTurn()).isFalse();
        assertThat(ps2.isRetreatedThisTurn()).isFalse();
        assertThat(ps2.isSupporterPlayedThisTurn()).isFalse();
        assertThat(ps2.isStadiumPlayedThisTurn()).isFalse();
        assertThat(ps2.isSetupConfirmed()).isFalse();
    }

    @Test
    @DisplayName("reset — GameState is reset to SETUP with zeroed turn fields")
    void reset_gameStateSetToSetup() {
        resetter.reset(state);

        assertThat(state.getMatchState()).isEqualTo(MatchState.SETUP);
        assertThat(state.getCurrentPhase()).isNull();
        assertThat(state.getCurrentPlayer()).isNull();
        assertThat(state.getTurnNumber()).isZero();
        assertThat(state.getPendingPrizeSelections()).isZero();
        assertThat(state.getPendingPromotions()).isEmpty();
        assertThat(state.getSharedField()).isNull();
        assertThat(state.getSetupPhase()).isNull();
        assertThat(state.getCoinFlipChooser()).isNull();
        assertThat(state.getCoinFlipWinner()).isNull();
        assertThat(state.getSetupMulligans()).isEmpty();
        assertThat(state.getSetupMulliganBonusChoices()).isEmpty();
    }

    // ----- helpers -----

    private static Card card(String id) {
        return Card.builder().id(id).type(CardType.POKEMON_BASICO).build();
    }
}
