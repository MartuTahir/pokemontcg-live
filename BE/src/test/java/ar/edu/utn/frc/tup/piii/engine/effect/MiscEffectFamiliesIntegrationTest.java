package ar.edu.utn.frc.tup.piii.engine.effect;

import static org.assertj.core.api.Assertions.assertThat;

import ar.edu.utn.frc.tup.piii.configs.GameEngineConfig;
import ar.edu.utn.frc.tup.piii.engine.damage.AttackHandler;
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
import ar.edu.utn.frc.tup.piii.engine.event.DefaultMatchEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Attack;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.ElementType;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import ar.edu.utn.frc.tup.piii.engine.model.status.StatusCondition;
import ar.edu.utn.frc.tup.piii.engine.effect.ability.passive.PassiveAbilityRegistry;
import ar.edu.utn.frc.tup.piii.engine.status.CoinFlipper;
import ar.edu.utn.frc.tup.piii.engine.status.DefaultStatusEffectManager;
import ar.edu.utn.frc.tup.piii.engine.status.StatusEffectManager;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * End-to-end RF-01c walkthrough for the misc effect families (#471): wires the
 * real {@link GameEngineConfig#attackEffectRegistry} so each attack name
 * resolves to the correct strategy and runs through the full handler chain.
 */
class MiscEffectFamiliesIntegrationTest {

    private static final CoinFlipper ALWAYS_HEADS = () -> true;
    private static final StatusEffectManager STATUS_EFFECTS =
            new DefaultStatusEffectManager(ALWAYS_HEADS);
    private static final DeckShuffler NOOP_SHUFFLER = deck -> { };
    /** Always picks index 0: deterministic for Astonish. */
    private static final RandomPicker FIRST_PICKER = bound -> 0;
    private static final PassiveAbilityRegistry NO_PASSIVES = new PassiveAbilityRegistry(Map.of());

    private final MatchEventPublisher events = new DefaultMatchEventPublisher();
    private final AttackEffectRegistry registry = new GameEngineConfig()
            .attackEffectRegistry(STATUS_EFFECTS, ALWAYS_HEADS, events, NOOP_SHUFFLER, FIRST_PICKER, NO_PASSIVES);

    private final List<AttackHandler> fullChain = List.of(
            new ValidateEnergyHandler(),
            new ConfusionCheckHandler(ALWAYS_HEADS),
            new AttackerSelectionsHandler(registry),
            new AttackPrerequisitesHandler(STATUS_EFFECTS),
            new CancelModifiersHandler(registry),
            new CalculateDamageHandler(NO_PASSIVES),
            new PostDamageEffectsHandler(registry));

    private final DamageCalculator calculator =
            new DefaultDamageCalculator(new DefaultAttackPipeline(fullChain));

    // ── Refresh ──────────────────────────────────────────────────────────────

    @Test
    @DisplayName("Refresh: heals 30 HP on attacker and removes attacker's conditions")
    void refresh_healsAndRemovesConditions() {
        // Attacker has 30 HP damage and is poisoned
        CardInPlay attacker = CardInPlay.builder()
                .card(Card.builder().id("xy1-85").hp(100).elementType(ElementType.WATER).build())
                .damageCounters(3)   // 30 HP damage
                .build();
        STATUS_EFFECTS.apply(attacker, StatusCondition.ENVENENADO);

        CardInPlay defender = simpleDefender();
        GameState state = duelWithSides(
                Player.ONE, attacker, List.of(), playerState(attacker),
                defender, List.of(), playerState(defender));

        calculator.compute(state, attack("Refresh"), List.of());

        assertThat(attacker.getDamageCounters())
                .as("30 HP healed = 3 counters removed")
                .isZero();
        assertThat(attacker.getConditions())
                .as("conditions cleared by RemoveAllConditionsEffect")
                .isEmpty();
    }

    // ── Hammer Arm ───────────────────────────────────────────────────────────

    @Test
    @DisplayName("Hammer Arm: discards top card of opponent's deck")
    void hammerArm_discardsTopOfDefenderDeck() {
        Card topCard = Card.builder().id("top").name("Top").build();
        Card bottomCard = Card.builder().id("bot").name("Bottom").build();

        PlayerState defSide = PlayerState.builder()
                .activePokemon(simpleDefender())
                .deckPile(new ArrayDeque<>(List.of(topCard, bottomCard)))
                .discardPile(new ArrayList<>())
                .hand(new ArrayList<>())
                .bench(new ArrayList<>())
                .build();

        CardInPlay attacker = simpleAttacker();
        GameState state = duelFull(Player.ONE,
                attacker, simplePlayerState(attacker),
                defSide.getActivePokemon(), defSide);

        calculator.compute(state, attack("Hammer Arm"), List.of());

        assertThat(defSide.getDiscardPile()).containsExactly(topCard);
        assertThat(new ArrayList<>(defSide.getDeckPile())).containsExactly(bottomCard);
    }

    // ── Joust ────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("Joust: discards Tool attached to defender, Tool lands in defender's discard")
    void joust_discardsDefenderTool() {
        Card tool = Card.builder().id("xy1-121").name("Muscle Band").build();
        CardInPlay defender = CardInPlay.builder()
                .card(Card.builder().id("xy1-80").hp(100).elementType(ElementType.METAL).build())
                .attachedTool(tool)
                .build();

        PlayerState defSide = PlayerState.builder()
                .activePokemon(defender)
                .deckPile(new ArrayDeque<>())
                .discardPile(new ArrayList<>())
                .hand(new ArrayList<>())
                .bench(new ArrayList<>())
                .build();

        CardInPlay attacker = simpleAttacker();
        GameState state = duelFull(Player.ONE,
                attacker, simplePlayerState(attacker),
                defender, defSide);

        calculator.compute(state, attack("Joust"), List.of());

        assertThat(defender.getAttachedTool())
                .as("tool must have been removed from defender")
                .isNull();
        assertThat(defSide.getDiscardPile())
                .as("tool must be in the defender's discard pile")
                .containsExactly(tool);
    }

    // ── Astonish ─────────────────────────────────────────────────────────────

    @Test
    @DisplayName("Astonish: shuffles first card from opponent's hand into their deck (picker=0)")
    void astonish_shufflesFirstHandCardIntoDeck() {
        Card handCard0 = Card.builder().id("h0").name("H0").build();
        Card handCard1 = Card.builder().id("h1").name("H1").build();

        PlayerState defSide = PlayerState.builder()
                .activePokemon(simpleDefender())
                .hand(new ArrayList<>(List.of(handCard0, handCard1)))
                .deckPile(new ArrayDeque<>())
                .discardPile(new ArrayList<>())
                .bench(new ArrayList<>())
                .build();

        CardInPlay attacker = simpleAttacker();
        GameState state = duelFull(Player.ONE,
                attacker, simplePlayerState(attacker),
                defSide.getActivePokemon(), defSide);

        calculator.compute(state, attack("Astonish"), List.of());

        assertThat(defSide.getHand())
                .as("first card (index 0) removed from hand")
                .containsExactly(handCard1);
        assertThat(defSide.getDeckPile())
                .as("removed card added to deck")
                .containsExactly(handCard0);
    }

    @Test
    @DisplayName("Astonish: empty hand is a no-op")
    void astonish_emptyHand_isNoOp() {
        PlayerState defSide = PlayerState.builder()
                .activePokemon(simpleDefender())
                .hand(new ArrayList<>())
                .deckPile(new ArrayDeque<>())
                .discardPile(new ArrayList<>())
                .bench(new ArrayList<>())
                .build();

        CardInPlay attacker = simpleAttacker();
        GameState state = duelFull(Player.ONE,
                attacker, simplePlayerState(attacker),
                defSide.getActivePokemon(), defSide);

        calculator.compute(state, attack("Astonish"), List.of());

        assertThat(defSide.getHand()).isEmpty();
        assertThat(defSide.getDeckPile()).isEmpty();
    }

    // ── Devastating Wind ─────────────────────────────────────────────────────

    @Test
    @DisplayName("Devastating Wind: opponent shuffles hand into deck, then draws 4")
    void devastatingWind_shufflesAndDraws4() {
        Card h1 = Card.builder().id("h1").name("H1").build();
        Card h2 = Card.builder().id("h2").name("H2").build();
        Card d1 = Card.builder().id("d1").name("D1").build();
        Card d2 = Card.builder().id("d2").name("D2").build();
        Card d3 = Card.builder().id("d3").name("D3").build();

        // hand=[h1,h2], deck=[d1,d2,d3]
        // after merge (noop shuffle): deck=[d1,d2,d3,h1,h2]
        // draw 4: hand=[d1,d2,d3,h1]; deck=[h2]
        PlayerState defSide = PlayerState.builder()
                .activePokemon(simpleDefender())
                .hand(new ArrayList<>(List.of(h1, h2)))
                .deckPile(new ArrayDeque<>(List.of(d1, d2, d3)))
                .discardPile(new ArrayList<>())
                .bench(new ArrayList<>())
                .build();

        CardInPlay attacker = simpleAttacker();
        GameState state = duelFull(Player.ONE,
                attacker, simplePlayerState(attacker),
                defSide.getActivePokemon(), defSide);

        calculator.compute(state, attack("Devastating Wind"), List.of());

        assertThat(defSide.getHand()).containsExactly(d1, d2, d3, h1);
        assertThat(new ArrayList<>(defSide.getDeckPile())).containsExactly(h2);
    }

    // --- helpers ------------------------------------------------------------

    private static CardInPlay simpleAttacker() {
        return CardInPlay.builder()
                .card(Card.builder().id("atk").hp(100)
                        .elementType(ElementType.COLORLESS).build())
                .build();
    }

    private static CardInPlay simpleDefender() {
        return CardInPlay.builder()
                .card(Card.builder().id("def").hp(100)
                        .elementType(ElementType.COLORLESS).build())
                .build();
    }

    private static PlayerState playerState(CardInPlay active) {
        return PlayerState.builder()
                .activePokemon(active)
                .bench(new ArrayList<>())
                .deckPile(new ArrayDeque<>())
                .discardPile(new ArrayList<>())
                .hand(new ArrayList<>())
                .build();
    }

    private static PlayerState simplePlayerState(CardInPlay active) {
        return playerState(active);
    }

    /** Builds a GameState where both sides carry the full PlayerState objects. */
    private static GameState duelFull(
            Player current,
            CardInPlay attackerActive, PlayerState attackerSide,
            CardInPlay defenderActive, PlayerState defenderSide) {
        attackerSide.setActivePokemon(attackerActive);
        defenderSide.setActivePokemon(defenderActive);
        Map<Player, PlayerState> players = new EnumMap<>(Player.class);
        players.put(Player.ONE, attackerSide);
        players.put(Player.TWO, defenderSide);
        return GameState.builder().currentPlayer(current).players(players).build();
    }

    private static GameState duelWithSides(
            Player current,
            CardInPlay atkActive, List<CardInPlay> atkBench, PlayerState atkSide,
            CardInPlay defActive, List<CardInPlay> defBench, PlayerState defSide) {
        atkSide.setActivePokemon(atkActive);
        atkSide.setBench(new ArrayList<>(atkBench));
        defSide.setActivePokemon(defActive);
        defSide.setBench(new ArrayList<>(defBench));
        Map<Player, PlayerState> players = new EnumMap<>(Player.class);
        players.put(Player.ONE, atkSide);
        players.put(Player.TWO, defSide);
        return GameState.builder().currentPlayer(current).players(players).build();
    }

    private static Attack attack(String name) {
        return Attack.builder()
                .name(name)
                .baseDamage(0)
                .energyCost(List.of())
                .build();
    }
}
