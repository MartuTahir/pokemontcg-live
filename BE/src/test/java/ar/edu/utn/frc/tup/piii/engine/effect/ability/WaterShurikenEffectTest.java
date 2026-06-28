package ar.edu.utn.frc.tup.piii.engine.effect.ability;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ar.edu.utn.frc.tup.piii.engine.action.BoardPosition;
import ar.edu.utn.frc.tup.piii.engine.action.TargetRef;
import ar.edu.utn.frc.tup.piii.engine.effect.AbilityEffectException;
import ar.edu.utn.frc.tup.piii.engine.effect.EffectContext;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.CardType;
import ar.edu.utn.frc.tup.piii.engine.model.card.ElementType;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.MatchState;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import ar.edu.utn.frc.tup.piii.engine.model.state.TurnPhase;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class WaterShurikenEffectTest {

    private final WaterShurikenEffect effect =
            new WaterShurikenEffect(new AnyTargetDamageCounterEffect(3));

    // ---- happy paths ----

    @Test
    void activeTarget_placesThreeCountersAndMovesEnergyToDiscard() {
        Card waterEnergy = waterEnergy("we-1");
        CardInPlay oppActive = pokemon("opp-active");
        GameState state = state(List.of(waterEnergy), oppActive, null);
        EffectContext ctx = EffectContext.forAbility(
                List.of(TargetRef.active(Player.TWO)), "we-1", BoardPosition.active());

        effect.apply(state, ctx);

        PlayerState actor = state.getPlayers().get(Player.ONE);
        assertThat(actor.getHand()).doesNotContain(waterEnergy);
        assertThat(actor.getDiscardPile()).contains(waterEnergy);
        assertThat(oppActive.getDamageCounters()).isEqualTo(3);
    }

    @Test
    void benchTarget_placesThreeCountersOnBenchSlot() {
        Card waterEnergy = waterEnergy("we-1");
        CardInPlay bench0 = pokemon("bench-0");
        GameState state = state(List.of(waterEnergy), pokemon("opp-active"), bench0);
        EffectContext ctx = EffectContext.forAbility(
                List.of(TargetRef.bench(Player.TWO, 0)), "we-1", BoardPosition.active());

        effect.apply(state, ctx);

        assertThat(bench0.getDamageCounters()).isEqualTo(3);
    }

    // ---- rejection paths ----

    @Test
    void cardNotInHand_throwsWithoutMutation() {
        Card waterEnergy = waterEnergy("we-missing");
        CardInPlay oppActive = pokemon("opp-active");
        GameState state = state(List.of(), oppActive, null); // hand is empty
        EffectContext ctx = EffectContext.forAbility(
                List.of(TargetRef.active(Player.TWO)), "we-missing", BoardPosition.active());

        assertThatThrownBy(() -> effect.apply(state, ctx))
                .isInstanceOf(AbilityEffectException.class);
        assertThat(oppActive.getDamageCounters()).isZero();
    }

    @Test
    void cardIsNotWaterEnergy_throwsWithoutMutation() {
        Card fire = Card.builder().id("fire-1").name("Fire Energy")
                .type(CardType.ENERGIA_BASICA).elementType(ElementType.FIRE).build();
        CardInPlay oppActive = pokemon("opp-active");
        GameState state = state(List.of(fire), oppActive, null);
        EffectContext ctx = EffectContext.forAbility(
                List.of(TargetRef.active(Player.TWO)), "fire-1", BoardPosition.active());

        assertThatThrownBy(() -> effect.apply(state, ctx))
                .isInstanceOf(AbilityEffectException.class);
        assertThat(oppActive.getDamageCounters()).isZero();
    }

    @Test
    void targetMissing_throwsWithoutEnergyMoved() {
        Card waterEnergy = waterEnergy("we-1");
        GameState state = state(List.of(waterEnergy), null, null); // no opponent active
        EffectContext ctx = EffectContext.forAbility(
                List.of(TargetRef.active(Player.TWO)), "we-1", BoardPosition.active());

        assertThatThrownBy(() -> effect.apply(state, ctx))
                .isInstanceOf(AbilityEffectException.class);
        // energy must not have been moved
        assertThat(state.getPlayers().get(Player.ONE).getHand()).contains(waterEnergy);
    }

    @Test
    void ownSideTarget_throwsWithoutMutation() {
        Card waterEnergy = waterEnergy("we-1");
        CardInPlay ownActive = pokemon("own-active");
        GameState state = stateWithOwnActive(List.of(waterEnergy), ownActive);
        EffectContext ctx = EffectContext.forAbility(
                List.of(TargetRef.active(Player.ONE)), "we-1", BoardPosition.active());

        assertThatThrownBy(() -> effect.apply(state, ctx))
                .isInstanceOf(AbilityEffectException.class);
        assertThat(ownActive.getDamageCounters()).isZero();
    }

    // ---- helpers ----

    private static Card waterEnergy(String id) {
        return Card.builder().id(id).name("Water Energy")
                .type(CardType.ENERGIA_BASICA).elementType(ElementType.WATER).build();
    }

    private static CardInPlay pokemon(String id) {
        if (id == null) return null;
        return CardInPlay.builder()
                .card(Card.builder().id(id).name(id).type(CardType.POKEMON_BASICO).hp(100).build())
                .build();
    }

    private static GameState state(List<Card> hand, CardInPlay oppActive, CardInPlay oppBench0) {
        Map<Player, PlayerState> players = new EnumMap<>(Player.class);
        players.put(Player.ONE, PlayerState.builder()
                .activePokemon(pokemon("greninja"))
                .hand(new ArrayList<>(hand))
                .build());
        PlayerState.PlayerStateBuilder twoBuilder = PlayerState.builder()
                .activePokemon(oppActive);
        if (oppBench0 != null) {
            twoBuilder.bench(new ArrayList<>(List.of(oppBench0)));
        }
        players.put(Player.TWO, twoBuilder.build());
        return GameState.builder()
                .matchState(MatchState.ACTIVE)
                .currentPhase(TurnPhase.MAIN)
                .currentPlayer(Player.ONE)
                .players(players)
                .build();
    }

    private static GameState stateWithOwnActive(List<Card> hand, CardInPlay ownActive) {
        Map<Player, PlayerState> players = new EnumMap<>(Player.class);
        players.put(Player.ONE, PlayerState.builder()
                .activePokemon(ownActive)
                .hand(new ArrayList<>(hand))
                .build());
        players.put(Player.TWO, PlayerState.builder()
                .activePokemon(pokemon("opp"))
                .build());
        return GameState.builder()
                .matchState(MatchState.ACTIVE)
                .currentPhase(TurnPhase.MAIN)
                .currentPlayer(Player.ONE)
                .players(players)
                .build();
    }
}
