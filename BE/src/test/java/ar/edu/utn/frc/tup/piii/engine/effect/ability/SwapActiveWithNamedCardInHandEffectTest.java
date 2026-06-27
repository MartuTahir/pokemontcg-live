package ar.edu.utn.frc.tup.piii.engine.effect.ability;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ar.edu.utn.frc.tup.piii.engine.effect.AbilityEffectException;
import ar.edu.utn.frc.tup.piii.engine.effect.EffectContext;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import ar.edu.utn.frc.tup.piii.engine.model.status.StatusCondition;
import ar.edu.utn.frc.tup.piii.engine.modifier.PreventDamageModifier;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class SwapActiveWithNamedCardInHandEffectTest {

    private final SwapActiveWithNamedCardInHandEffect effect =
            new SwapActiveWithNamedCardInHandEffect("Aegislash");

    @Test
    void swapsActiveCardWithFirstNamedCardInHandAndPreservesMutableState() {
        Card original = card("xy1-85", "Aegislash");
        Card incoming = card("xy1-86", "Aegislash");
        Card other = card("xy1-1", "Fennekin");
        Card energy = card("energy", "Metal Energy");
        Card tool = card("tool", "Hard Charm");
        CardInPlay active = CardInPlay.builder()
                .card(original)
                .damageCounters(4)
                .attachedEnergies(new ArrayList<>(List.of(energy)))
                .attachedTool(tool)
                .conditions(new ArrayList<>(List.of(StatusCondition.CONFUNDIDO)))
                .enteredPlayThisTurn(true)
                .build();
        active.addModifier(new PreventDamageModifier(Player.ONE, 1));
        active.getAbilitiesUsedThisTurn().add("Stance Change");
        GameState state = state(active, new ArrayList<>(List.of(other, incoming)));

        effect.apply(state, EffectContext.none());

        PlayerState board = state.getPlayers().get(Player.ONE);
        assertThat(board.getActivePokemon()).isSameAs(active);
        assertThat(active.getCard()).isSameAs(incoming);
        assertThat(active.getAttachedEnergies()).containsExactly(energy);
        assertThat(active.getAttachedTool()).isSameAs(tool);
        assertThat(active.getDamageCounters()).isEqualTo(4);
        assertThat(active.getConditions()).containsExactly(StatusCondition.CONFUNDIDO);
        assertThat(active.getActiveModifiers()).hasSize(1);
        assertThat(active.isEnteredPlayThisTurn()).isTrue();
        assertThat(active.getAbilitiesUsedThisTurn()).containsExactly("Stance Change");
        assertThat(board.getHand()).containsExactly(other, original);
    }

    @Test
    void originalActiveCardGoesToHand() {
        Card original = card("xy1-85", "Aegislash");
        Card incoming = card("xy1-86", "Aegislash");
        CardInPlay active = CardInPlay.builder().card(original).build();
        GameState state = state(active, new ArrayList<>(List.of(incoming)));

        effect.apply(state, EffectContext.none());

        assertThat(state.getPlayers().get(Player.ONE).getHand()).containsExactly(original);
    }

    @Test
    void failsWhenRequiredCardIsNotInHand() {
        CardInPlay active = CardInPlay.builder().card(card("xy1-85", "Aegislash")).build();
        GameState state = state(active, new ArrayList<>(List.of(card("xy1-1", "Fennekin"))));

        assertThatThrownBy(() -> effect.apply(state, EffectContext.none()))
                .isInstanceOf(AbilityEffectException.class)
                .hasMessageContaining("Aegislash is not in hand");
    }

    private static GameState state(CardInPlay active, List<Card> hand) {
        Map<Player, PlayerState> players = new EnumMap<>(Player.class);
        players.put(Player.ONE, PlayerState.builder()
                .activePokemon(active)
                .hand(hand)
                .build());
        players.put(Player.TWO, PlayerState.builder().build());
        return GameState.builder()
                .currentPlayer(Player.ONE)
                .players(players)
                .build();
    }

    private static Card card(String id, String name) {
        return Card.builder().id(id).name(name).build();
    }
}