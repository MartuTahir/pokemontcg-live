package ar.edu.utn.frc.tup.piii.engine.effect.ability;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ar.edu.utn.frc.tup.piii.engine.action.BoardPosition;
import ar.edu.utn.frc.tup.piii.engine.effect.AbilityEffectException;
import ar.edu.utn.frc.tup.piii.engine.effect.EffectContext;
import ar.edu.utn.frc.tup.piii.engine.effect.SearchDestination;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.CardType;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.MatchState;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import ar.edu.utn.frc.tup.piii.engine.model.state.TriggerKind;
import ar.edu.utn.frc.tup.piii.engine.model.state.TurnPhase;
import ar.edu.utn.frc.tup.piii.engine.model.status.StatusCondition;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class UpsideDownEvolutionEffectTest {

    private final UpsideDownEvolutionEffect effect = new UpsideDownEvolutionEffect("Malamar");

    // ---- happy path ----

    @Test
    void happyPath_setsPendingStateAndLeavesSlotUntouched() {
        CardInPlay inkay = inkayWithConfusion();
        Card malamar = malamar("malamar-1");
        GameState state = stateWithDeck(inkay, List.of(malamar));
        BoardPosition inkayPos = BoardPosition.active();
        EffectContext ctx = EffectContext.forAbility(List.of(), null, inkayPos);

        effect.apply(state, ctx);

        // Pending deck search must be set with EVOLVE_FROM_DECK destination
        assertThat(state.getPendingDeckSearch()).isNotNull();
        assertThat(state.getPendingDeckSearch().destination())
                .isEqualTo(SearchDestination.EVOLVE_FROM_DECK);
        assertThat(state.getPendingDeckSearch().filter().matches(malamar)).isTrue();
        // Discriminator fields must be set
        assertThat(state.getPendingTriggerKind()).isEqualTo(TriggerKind.ABILITY);
        assertThat(state.getPendingTriggerSource()).isEqualTo(inkayPos);
        // Phase must be AWAIT_DECK_SEARCH
        assertThat(state.getCurrentPhase()).isEqualTo(TurnPhase.AWAIT_DECK_SEARCH);
        // The Inkay slot itself must NOT have been mutated yet (that happens on resume)
        assertThat(inkay.getCard().getName()).isEqualTo("Inkay");
    }

    @Test
    void happyPath_doesNotMarkUsedInsideStrategy() {
        // Mark-used happens in DefaultGameEngine.useAbility(), not in the strategy itself.
        CardInPlay inkay = inkayWithConfusion();
        GameState state = stateWithDeck(inkay, List.of(malamar("malamar-1")));
        EffectContext ctx = EffectContext.forAbility(List.of(), null, BoardPosition.active());

        effect.apply(state, ctx);

        assertThat(inkay.getAbilitiesUsedThisTurn()).isEmpty();
    }

    @Test
    void happyPath_deckSearchSpecUsesEvolveName() {
        CardInPlay inkay = inkayWithConfusion();
        Card malamar = malamar("malamar-1");
        Card unrelated = Card.builder().id("other").name("Froakie")
                .type(CardType.POKEMON_BASICO).build();
        GameState state = stateWithDeck(inkay, List.of(malamar, unrelated));
        EffectContext ctx = EffectContext.forAbility(List.of(), null, BoardPosition.active());

        effect.apply(state, ctx);

        assertThat(state.getPendingDeckSearch().filter().matches(malamar)).isTrue();
        assertThat(state.getPendingDeckSearch().filter().matches(unrelated)).isFalse();
    }

    // ---- rejection paths: must not mutate state ----

    @Test
    void inkayNotConfused_throwsWithoutMutation() {
        CardInPlay inkay = inkayWithoutConditions();
        Card malamar = malamar("malamar-1");
        GameState state = stateWithDeck(inkay, List.of(malamar));
        EffectContext ctx = EffectContext.forAbility(List.of(), null, BoardPosition.active());

        assertThatThrownBy(() -> effect.apply(state, ctx))
                .isInstanceOf(AbilityEffectException.class);
        assertThat(state.getPendingDeckSearch()).isNull();
        assertThat(state.getPendingTriggerKind()).isNull();
    }

    @Test
    void noMalamarInDeck_throwsWithoutMutation() {
        CardInPlay inkay = inkayWithConfusion();
        GameState state = stateWithDeck(inkay, List.of()); // empty deck
        EffectContext ctx = EffectContext.forAbility(List.of(), null, BoardPosition.active());

        assertThatThrownBy(() -> effect.apply(state, ctx))
                .isInstanceOf(AbilityEffectException.class);
        assertThat(state.getPendingDeckSearch()).isNull();
        assertThat(state.getPendingTriggerKind()).isNull();
    }

    // ---- helpers ----

    private static CardInPlay inkayWithConfusion() {
        Card inkayCard = Card.builder().id("xy1-52").name("Inkay")
                .type(CardType.POKEMON_BASICO).hp(60).build();
        CardInPlay slot = CardInPlay.builder().card(inkayCard).build();
        slot.getConditions().add(StatusCondition.CONFUNDIDO);
        return slot;
    }

    private static CardInPlay inkayWithoutConditions() {
        Card inkayCard = Card.builder().id("xy1-52").name("Inkay")
                .type(CardType.POKEMON_BASICO).hp(60).build();
        return CardInPlay.builder().card(inkayCard).build();
    }

    private static Card malamar(String id) {
        return Card.builder().id(id).name("Malamar")
                .type(CardType.POKEMON_FASE_1).hp(90).build();
    }

    private static GameState stateWithDeck(CardInPlay inkay, List<Card> deckCards) {
        Map<Player, PlayerState> players = new EnumMap<>(Player.class);
        players.put(Player.ONE, PlayerState.builder()
                .activePokemon(inkay)
                .deckPile(new ArrayDeque<>(deckCards))
                .build());
        players.put(Player.TWO, PlayerState.builder()
                .activePokemon(CardInPlay.builder()
                        .card(Card.builder().id("opp").name("opp")
                                .type(CardType.POKEMON_BASICO).hp(60).build())
                        .build())
                .build());
        return GameState.builder()
                .matchState(MatchState.ACTIVE)
                .currentPhase(TurnPhase.MAIN)
                .currentPlayer(Player.ONE)
                .players(players)
                .build();
    }
}
