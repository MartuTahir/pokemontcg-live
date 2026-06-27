package ar.edu.utn.frc.tup.piii.match.snapshot;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.CardType;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.MatchState;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import ar.edu.utn.frc.tup.piii.engine.model.state.SetupPhase;
import ar.edu.utn.frc.tup.piii.engine.model.state.StadiumInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.state.TurnPhase;
import ar.edu.utn.frc.tup.piii.engine.model.status.StatusCondition;
import ar.edu.utn.frc.tup.piii.match.CardRegistry;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for the snapshot serialization round-trip. The {@link CardRegistry}
 * is stubbed to return the canonical card per id, mirroring the Flyweight pool
 * on reconstruction. No Spring context — pure POJO wiring.
 */
class GameStateCodecTest {

    private final Map<String, Card> registry = new HashMap<>();
    private GameStateCodec codec;

    @BeforeEach
    void setUp() {
        CardRegistry cardRegistry = mock(CardRegistry.class);
        when(cardRegistry.forId(anyString()))
                .thenAnswer(invocation -> registry.get(invocation.<String>getArgument(0)));
        codec = new GameStateCodec(new ObjectMapper(), new GameStateSnapshotMapper(cardRegistry, () -> true));
    }

    private Card card(String id) {
        Card built = Card.builder().id(id).name("Card " + id).type(CardType.POKEMON_BASICO).build();
        registry.put(id, built);
        return built;
    }

    @Nested
    @DisplayName("RF-05: reconstruction is identical to the persisted state")
    class RoundTrip {

        @Test
        void preservesTurnLevelFields() {
            GameState original = GameState.builder()
                    .matchState(MatchState.ACTIVE)
                    .currentPhase(TurnPhase.MAIN)
                    .currentPlayer(Player.TWO)
                    .startingPlayer(Player.ONE)
                    .turnNumber(7)
                    .players(twoEmptyPlayers())
                    .build();

            GameState back = codec.deserialize(codec.serialize(original));

            assertThat(back.getMatchState()).isEqualTo(MatchState.ACTIVE);
            assertThat(back.getCurrentPhase()).isEqualTo(TurnPhase.MAIN);
            assertThat(back.getCurrentPlayer()).isEqualTo(Player.TWO);
            assertThat(back.getStartingPlayer()).isEqualTo(Player.ONE);
            assertThat(back.getTurnNumber()).isEqualTo(7);
        }

        @Test
        void preservesHiddenDeckOrder() {
            PlayerState board = PlayerState.builder()
                    .deckPile(new ArrayDeque<>(List.of(
                            card("xy1-5"), card("xy1-6"), card("xy1-7"), card("xy1-8"))))
                    .build();
            GameState original = activeStateWith(board, emptyBoard());

            GameState back = codec.deserialize(codec.serialize(original));

            assertThat(back.getPlayers().get(Player.ONE).getDeckPile())
                    .extracting(Card::getId)
                    .containsExactly("xy1-5", "xy1-6", "xy1-7", "xy1-8");
        }

        @Test
        void preservesEveryZoneAsCardIds() {
            PlayerState board = PlayerState.builder()
                    .hand(new ArrayList<>(List.of(card("xy1-3"), card("xy1-4"))))
                    .deckPile(new ArrayDeque<>(List.of(card("xy1-5"))))
                    .discardPile(new ArrayList<>(List.of(card("xy1-10"))))
                    .prizeCards(new ArrayList<>(List.of(card("xy1-11"), card("xy1-12"))))
                    .build();
            GameState original = activeStateWith(board, emptyBoard());

            PlayerState back = codec.deserialize(codec.serialize(original)).getPlayers().get(Player.ONE);

            assertThat(back.getHand()).extracting(Card::getId).containsExactly("xy1-3", "xy1-4");
            assertThat(back.getDiscardPile()).extracting(Card::getId).containsExactly("xy1-10");
            assertThat(back.getPrizeCards()).extracting(Card::getId).containsExactly("xy1-11", "xy1-12");
        }

        @Test
        void preservesActivePokemonBoardState() {
            CardInPlay active = CardInPlay.builder()
                    .card(card("xy1-1"))
                    .damageCounters(8)
                    .attachedEnergies(new ArrayList<>(List.of(card("xy1-energy"), card("xy1-energy2"))))
                    .attachedTool(card("xy1-tool"))
                    .conditions(new ArrayList<>(List.of(StatusCondition.ENVENENADO, StatusCondition.PARALIZADO)))
                    .enteredPlayThisTurn(true)
                    .abilitiesUsedThisTurn(new java.util.HashSet<>(List.of("Mystical Fire")))
                    .build();
            PlayerState board = PlayerState.builder().activePokemon(active).build();
            GameState original = activeStateWith(board, emptyBoard());

            CardInPlay back = codec.deserialize(codec.serialize(original))
                    .getPlayers().get(Player.ONE).getActivePokemon();

            assertThat(back.getCard().getId()).isEqualTo("xy1-1");
            assertThat(back.getDamageCounters()).isEqualTo(8);
            assertThat(back.getAttachedEnergies()).extracting(Card::getId)
                    .containsExactly("xy1-energy", "xy1-energy2");
            assertThat(back.getAttachedTool().getId()).isEqualTo("xy1-tool");
            assertThat(back.getConditions())
                    .containsExactly(StatusCondition.ENVENENADO, StatusCondition.PARALIZADO);
            assertThat(back.isEnteredPlayThisTurn()).isTrue();
            assertThat(back.getAbilitiesUsedThisTurn()).containsExactly("Mystical Fire");
        }

        @Test
        void preservesActiveModifiersBoardState() {
            CardInPlay active = CardInPlay.builder()
                    .card(card("xy1-1"))
                    .build();
            active.addModifier(new ar.edu.utn.frc.tup.piii.engine.modifier.PreventDamageModifier(Player.ONE, 1));
            active.addModifier(new ar.edu.utn.frc.tup.piii.engine.modifier.DamageReductionModifier(30, Player.TWO, 2));
            active.addModifier(new ar.edu.utn.frc.tup.piii.engine.modifier.DisableAttackModifier(Player.ONE, 1));
            active.addModifier(new ar.edu.utn.frc.tup.piii.engine.modifier.DisableRetreatModifier(Player.TWO, 1));
            active.addModifier(new ar.edu.utn.frc.tup.piii.engine.modifier.DisableAbilityModifier(Player.ONE, 1));
            active.addModifier(new ar.edu.utn.frc.tup.piii.engine.modifier.ReuseLockModifier("Darkness Blade", Player.TWO, 1));
            active.addModifier(new ar.edu.utn.frc.tup.piii.engine.modifier.ParryOnAttackModifier(() -> true, Player.ONE, 1));

            PlayerState board = PlayerState.builder().activePokemon(active).build();
            GameState original = activeStateWith(board, emptyBoard());

            GameState backState = codec.deserialize(codec.serialize(original));
            CardInPlay back = backState.getPlayers().get(Player.ONE).getActivePokemon();

            assertThat(back.getActiveModifiers()).hasSize(7);
            
            assertThat(back.getActiveModifiers().get(0)).isInstanceOf(ar.edu.utn.frc.tup.piii.engine.modifier.PreventDamageModifier.class);
            assertThat(back.getActiveModifiers().get(0).owner()).isEqualTo(Player.ONE);
            assertThat(back.getActiveModifiers().get(0).turnsRemaining()).isEqualTo(1);

            assertThat(back.getActiveModifiers().get(1)).isInstanceOf(ar.edu.utn.frc.tup.piii.engine.modifier.DamageReductionModifier.class);
            assertThat(((ar.edu.utn.frc.tup.piii.engine.modifier.DamageReductionModifier) back.getActiveModifiers().get(1)).amount()).isEqualTo(30);

            assertThat(back.getActiveModifiers().get(5)).isInstanceOf(ar.edu.utn.frc.tup.piii.engine.modifier.ReuseLockModifier.class);
            assertThat(((ar.edu.utn.frc.tup.piii.engine.modifier.ReuseLockModifier) back.getActiveModifiers().get(5)).attackName()).isEqualTo("Darkness Blade");

            assertThat(back.getActiveModifiers().get(6)).isInstanceOf(ar.edu.utn.frc.tup.piii.engine.modifier.ParryOnAttackModifier.class);
            assertThat(((ar.edu.utn.frc.tup.piii.engine.modifier.ParryOnAttackModifier) back.getActiveModifiers().get(6)).coinFlipper()).isNotNull();
        }

        @Test
        void deserializesLegacySnapshotWithoutActiveModifiers() {
            String json = "{\"cardId\":\"xy1-1\",\"damageCounters\":2,\"attachedEnergyIds\":[],\"attachedToolId\":null,\"conditions\":[],\"enteredPlayThisTurn\":false}";
            ObjectMapper mapper = new ObjectMapper();
            try {
                CardInPlaySnapshot snapshot = mapper.readValue(json, CardInPlaySnapshot.class);
                assertThat(snapshot.getActiveModifiers()).isNotNull().isEmpty();
                assertThat(snapshot.getAbilitiesUsedThisTurn()).isNotNull().isEmpty();
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }

        @Test
        void preservesBenchAndSharedStadium() {
            PlayerState board = PlayerState.builder()
                    .bench(new ArrayList<>(List.of(
                            CardInPlay.builder().card(card("xy1-2")).build())))
                    .build();
            GameState original = activeStateWith(board, emptyBoard());
            original.setSharedField(StadiumInPlay.builder()
                    .card(card("xy1-stadium")).owner(Player.TWO).build());

            GameState back = codec.deserialize(codec.serialize(original));

            assertThat(back.getPlayers().get(Player.ONE).getBench())
                    .extracting(inPlay -> inPlay.getCard().getId()).containsExactly("xy1-2");
            assertThat(back.getSharedField().getCard().getId()).isEqualTo("xy1-stadium");
            assertThat(back.getSharedField().getOwner()).isEqualTo(Player.TWO);
        }

        @Test
        void preservesSetupPhaseAndCoinFlipFields() {
            GameState original = GameState.builder()
                    .matchState(MatchState.SETUP)
                    .players(twoEmptyPlayers())
                    .setupPhase(SetupPhase.COIN_FLIP_PENDING)
                    .coinFlipChooser(Player.ONE)
                    .coinFlipWinner(null)
                    .build();

            GameState back = codec.deserialize(codec.serialize(original));

            assertThat(back.getSetupPhase()).isEqualTo(SetupPhase.COIN_FLIP_PENDING);
            assertThat(back.getCoinFlipChooser()).isEqualTo(Player.ONE);
            assertThat(back.getCoinFlipWinner()).isNull();
        }

        @Test
        void preservesCoinFlipWinnerOnChooseStarterPhase() {
            GameState original = GameState.builder()
                    .matchState(MatchState.SETUP)
                    .players(twoEmptyPlayers())
                    .setupPhase(SetupPhase.CHOOSE_STARTER_PENDING)
                    .coinFlipChooser(Player.ONE)
                    .coinFlipWinner(Player.TWO)
                    .build();

            GameState back = codec.deserialize(codec.serialize(original));

            assertThat(back.getSetupPhase()).isEqualTo(SetupPhase.CHOOSE_STARTER_PENDING);
            assertThat(back.getCoinFlipChooser()).isEqualTo(Player.ONE);
            assertThat(back.getCoinFlipWinner()).isEqualTo(Player.TWO);
        }

        @Test
        void handlesNullActiveAndNoStadium() {
            GameState original = activeStateWith(emptyBoard(), emptyBoard());

            GameState back = codec.deserialize(codec.serialize(original));

            assertThat(back.getPlayers().get(Player.ONE).getActivePokemon()).isNull();
            assertThat(back.getSharedField()).isNull();
        }

        @Test
        void reconstructedZonesAreMutable() {
            GameState back = codec.deserialize(codec.serialize(activeStateWith(emptyBoard(), emptyBoard())));
            PlayerState board = back.getPlayers().get(Player.ONE);

            board.getHand().add(card("xy1-new"));
            board.getDeckPile().addFirst(card("xy1-top"));

            assertThat(board.getHand()).extracting(Card::getId).contains("xy1-new");
            assertThat(board.getDeckPile().peekFirst().getId()).isEqualTo("xy1-top");
        }
    }

    @Test
    void deserializingCorruptPayloadFailsWithCodecException() {
        assertThatThrownBy(() -> codec.deserialize("{ not valid json"))
                .isInstanceOf(MatchStateCodecException.class);
    }

    private GameState activeStateWith(PlayerState one, PlayerState two) {
        Map<Player, PlayerState> players = new EnumMap<>(Player.class);
        players.put(Player.ONE, one);
        players.put(Player.TWO, two);
        return GameState.builder()
                .matchState(MatchState.ACTIVE)
                .currentPhase(TurnPhase.MAIN)
                .currentPlayer(Player.ONE)
                .startingPlayer(Player.ONE)
                .turnNumber(1)
                .players(players)
                .build();
    }

    private Map<Player, PlayerState> twoEmptyPlayers() {
        Map<Player, PlayerState> players = new EnumMap<>(Player.class);
        players.put(Player.ONE, emptyBoard());
        players.put(Player.TWO, emptyBoard());
        return players;
    }

    private PlayerState emptyBoard() {
        return PlayerState.builder().build();
    }
}
