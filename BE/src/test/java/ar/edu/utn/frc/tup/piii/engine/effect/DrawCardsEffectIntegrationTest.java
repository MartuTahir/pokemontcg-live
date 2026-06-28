package ar.edu.utn.frc.tup.piii.engine.effect;

import static org.assertj.core.api.Assertions.assertThat;

import ar.edu.utn.frc.tup.piii.engine.damage.DamageCalculator;
import ar.edu.utn.frc.tup.piii.engine.damage.DefaultAttackPipeline;
import ar.edu.utn.frc.tup.piii.engine.damage.DefaultDamageCalculator;
import ar.edu.utn.frc.tup.piii.engine.damage.handler.AttackPrerequisitesHandler;
import ar.edu.utn.frc.tup.piii.engine.damage.handler.AttackerSelectionsHandler;
import ar.edu.utn.frc.tup.piii.engine.damage.handler.CalculateDamageHandler;
import ar.edu.utn.frc.tup.piii.engine.damage.handler.CancelModifiersHandler;
import ar.edu.utn.frc.tup.piii.engine.damage.handler.ConfusionCheckHandler;
import ar.edu.utn.frc.tup.piii.engine.damage.handler.PostDamageEffectsHandler;
import ar.edu.utn.frc.tup.piii.engine.damage.handler.ValidateEnergyHandler;
import ar.edu.utn.frc.tup.piii.engine.event.CardDrawnEvent;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEvent;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEventListener;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Attack;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.ElementType;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import ar.edu.utn.frc.tup.piii.engine.effect.ability.passive.PassiveAbilityRegistry;
import ar.edu.utn.frc.tup.piii.engine.status.CoinFlipper;
import ar.edu.utn.frc.tup.piii.engine.status.DefaultStatusEffectManager;
import ar.edu.utn.frc.tup.piii.engine.status.StatusEffectManager;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * End-to-end RF-01c walkthrough for {@link DrawCardsEffect}: wires every
 * handler in order and verifies that each registered XY1 draw attack moves the
 * right number of cards from the attacker's real deck into their hand, leaving
 * the opponent's zones untouched and never triggering a deck-out (#461).
 */
class DrawCardsEffectIntegrationTest {

    private static final CoinFlipper ALWAYS_HEADS = () -> true;
    private static final StatusEffectManager STATUS_EFFECTS =
            new DefaultStatusEffectManager(ALWAYS_HEADS);
    private static final PassiveAbilityRegistry NO_PASSIVES = new PassiveAbilityRegistry(Map.of());

    private final RecordingPublisher events = new RecordingPublisher();
    private final AttackEffectRegistry registry = new AttackEffectRegistry(Map.of(
            "Me First",    new DrawCardsEffect(events, 1),
            "Double Draw", new DrawCardsEffect(events, 2),
            "Filch",       new DrawCardsEffect(events, 1)));

    private final DamageCalculator calculator = new DefaultDamageCalculator(
            new DefaultAttackPipeline(List.of(
                    new ValidateEnergyHandler(),
                    new ConfusionCheckHandler(ALWAYS_HEADS),
                    new AttackerSelectionsHandler(registry),
                    new AttackPrerequisitesHandler(STATUS_EFFECTS),
                    new CancelModifiersHandler(registry),
                    new CalculateDamageHandler(NO_PASSIVES),
                    new PostDamageEffectsHandler(registry))));

    @Test
    @DisplayName("Me First (Fletchling) roba 1 carta del mazo del atacante a su mano")
    void meFirst_drawsOneCard() {
        GameState state = duelWithAttackerDeck(3);

        calculator.compute(state, draw("Me First"), List.of());

        PlayerState attacker = state.getPlayers().get(Player.ONE);
        assertThat(attacker.getHand()).hasSize(1);
        assertThat(attacker.getDeckPile()).hasSize(2);
        assertThat(events.drawn).containsExactly(new CardDrawnEvent(Player.ONE, 1));
    }

    @Test
    @DisplayName("Double Draw (Lunatone) roba 2 cartas")
    void doubleDraw_drawsTwoCards() {
        GameState state = duelWithAttackerDeck(5);

        calculator.compute(state, draw("Double Draw"), List.of());

        PlayerState attacker = state.getPlayers().get(Player.ONE);
        assertThat(attacker.getHand()).hasSize(2);
        assertThat(attacker.getDeckPile()).hasSize(3);
        assertThat(events.drawn).containsExactly(new CardDrawnEvent(Player.ONE, 2));
    }

    @Test
    @DisplayName("Filch (Sableye) roba 1 carta")
    void filch_drawsOneCard() {
        GameState state = duelWithAttackerDeck(2);

        calculator.compute(state, draw("Filch"), List.of());

        PlayerState attacker = state.getPlayers().get(Player.ONE);
        assertThat(attacker.getHand()).hasSize(1);
        assertThat(attacker.getDeckPile()).hasSize(1);
        assertThat(events.drawn).containsExactly(new CardDrawnEvent(Player.ONE, 1));
    }

    @Test
    @DisplayName("El robo afecta solo al atacante: mazo y mano del rival quedan intactos")
    void drawTouchesOnlyAttacker() {
        GameState state = duelWithAttackerDeck(4);

        calculator.compute(state, draw("Double Draw"), List.of());

        PlayerState opponent = state.getPlayers().get(Player.TWO);
        assertThat(opponent.getHand()).isEmpty();
        assertThat(opponent.getDeckPile()).hasSize(4);
    }

    @Test
    @DisplayName("Mazo agotado a mitad: roba lo que queda sin disparar deck-out")
    void deckRunsShort_drawsRemainderWithoutDeckOut() {
        GameState state = duelWithAttackerDeck(1);  // attack wants 2, only 1 available

        calculator.compute(state, draw("Double Draw"), List.of());

        PlayerState attacker = state.getPlayers().get(Player.ONE);
        assertThat(attacker.getHand()).hasSize(1);
        assertThat(attacker.getDeckPile()).isEmpty();
        assertThat(events.drawn).containsExactly(new CardDrawnEvent(Player.ONE, 1));
    }

    // --- helpers ------------------------------------------------------------

    private static Attack draw(String name) {
        return Attack.builder()
                .name(name)
                .baseDamage(0)
                .energyCost(List.of(ElementType.COLORLESS))
                .build();
    }

    private static GameState duelWithAttackerDeck(int attackerDeckSize) {
        Map<Player, PlayerState> players = new EnumMap<>(Player.class);
        players.put(Player.ONE, PlayerState.builder()
                .activePokemon(pokemon(List.of(ElementType.COLORLESS)))
                .deckPile(freshDeck("p1", attackerDeckSize))
                .hand(new ArrayList<>())
                .build());
        players.put(Player.TWO, PlayerState.builder()
                .activePokemon(pokemon(List.of()))
                .deckPile(freshDeck("p2", 4))
                .hand(new ArrayList<>())
                .build());
        return GameState.builder().currentPlayer(Player.ONE).players(players).build();
    }

    private static Deque<Card> freshDeck(String prefix, int size) {
        Deque<Card> deck = new ArrayDeque<>();
        for (int i = 0; i < size; i++) {
            deck.add(Card.builder().id(prefix + "-" + i).name("Card " + i).build());
        }
        return deck;
    }

    private static CardInPlay pokemon(List<ElementType> energies) {
        Card card = Card.builder().hp(100).elementType(ElementType.COLORLESS).build();
        List<Card> attached = new ArrayList<>();
        for (ElementType e : energies) {
            attached.add(Card.builder().elementType(e).build());
        }
        return CardInPlay.builder().card(card).attachedEnergies(attached).build();
    }

    private static final class RecordingPublisher implements MatchEventPublisher {
        private final List<CardDrawnEvent> drawn = new ArrayList<>();

        @Override
        public void register(MatchEventListener listener) {
            // not exercised
        }

        @Override
        public void publish(MatchEvent event) {
            if (event instanceof CardDrawnEvent draw) {
                drawn.add(draw);
            }
        }
    }
}
