package ar.edu.utn.frc.tup.piii.engine.effect;

import static org.assertj.core.api.Assertions.assertThat;

import ar.edu.utn.frc.tup.piii.configs.GameEngineConfig;
import ar.edu.utn.frc.tup.piii.engine.action.TargetRef;
import ar.edu.utn.frc.tup.piii.engine.damage.AttackHandler;
import ar.edu.utn.frc.tup.piii.engine.damage.AttackResolution;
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
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * End-to-end RF-01c walkthrough for the interactive attack families re-pointed
 * to real XY1 cards (#464). Wires the REAL
 * {@link GameEngineConfig#attackEffectRegistry} and runs each attack through the
 * full handler chain via {@link DamageCalculator#compute}, asserting the
 * gameplay outcome (not just the registry wiring):
 *
 * <ul>
 *   <li>Snipe (BenchTargetDamage) — Mach Punch / Wild Barking / Break Through:
 *       damages the chosen Benched Pokémon.</li>
 *   <li>Forced switch — Knock Back: surfaces {@code needsForcedSwitch}.</li>
 *   <li>Deck search — Nasty Plot: surfaces a {@code pendingDeckSearch} spec.</li>
 * </ul>
 *
 * <p>Attacks are built with {@code baseDamage(0)} so the assertions isolate the
 * #464 post-damage effect from the regular damage calculation (covered
 * elsewhere).</p>
 */
class Xy1InteractiveAttackBehaviorIntegrationTest {

    private static final CoinFlipper ALWAYS_HEADS = () -> true;
    private static final StatusEffectManager STATUS_EFFECTS =
            new DefaultStatusEffectManager(ALWAYS_HEADS);
    private static final DeckShuffler NOOP_SHUFFLER = deck -> { };
    private static final RandomPicker FIRST_PICKER = bound -> 0;

    private final MatchEventPublisher events = new DefaultMatchEventPublisher();
    private static final PassiveAbilityRegistry NO_PASSIVES = new PassiveAbilityRegistry(Map.of());

    private final AttackEffectRegistry registry = new GameEngineConfig()
            .attackEffectRegistry(STATUS_EFFECTS, ALWAYS_HEADS, events, NOOP_SHUFFLER, FIRST_PICKER,
                    NO_PASSIVES);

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

    // ── Snipe: BenchTargetDamageEffect ─────────────────────────────────────────

    @ParameterizedTest(name = "{0} → {1} counters al banca rival elegido")
    @CsvSource({
        "Mach Punch, 1",     // Ledian (xy1-7): 10 damage
        "Wild Barking, 2",   // Stoutland (xy1-110): 20 damage
        "Break Through, 3",  // Xerneas-EX (xy1-97/146): 30 damage
    })
    @DisplayName("Snipe: daña al Pokémon de banca rival elegido por el atacante")
    void benchSnipe_dealsDamageToChosenOpponentBench(String attackName, int expectedCounters) {
        CardInPlay benched = pokemon(100);
        GameState state = duel(
                side(pokemon(100), List.of()),
                side(pokemon(100), List.of(benched)));

        AttackResolution res = calculator.compute(
                state, attack(attackName), List.of(TargetRef.bench(Player.TWO, 0)));

        assertThat(benched.getDamageCounters())
                .as("daño aplicado al banca elegido")
                .isEqualTo(expectedCounters);
        assertThat(res.needsForcedSwitch()).isFalse();
        assertThat(res.pendingDeckSearch()).isNull();
    }

    @Test
    @DisplayName("Snipe: sin target elegido es no-op (no rompe)")
    void benchSnipe_withoutTarget_isNoOp() {
        CardInPlay benched = pokemon(100);
        GameState state = duel(
                side(pokemon(100), List.of()),
                side(pokemon(100), List.of(benched)));

        calculator.compute(state, attack("Mach Punch"), List.of());

        assertThat(benched.getDamageCounters()).isZero();
    }

    // ── Forced switch: ForcedSwitchEffect ──────────────────────────────────────

    @Test
    @DisplayName("Knock Back: con banca rival pide cambio forzado del defensor")
    void knockBack_withOpponentBench_triggersForcedSwitch() {
        GameState state = duel(
                side(pokemon(100), List.of()),
                side(pokemon(100), List.of(pokemon(100))));

        AttackResolution res = calculator.compute(state, attack("Knock Back"), List.of());

        assertThat(res.needsForcedSwitch()).isTrue();
        assertThat(res.pendingDeckSearch()).isNull();
    }

    @Test
    @DisplayName("Knock Back: sin banca rival no hay cambio forzado")
    void knockBack_emptyOpponentBench_noForcedSwitch() {
        GameState state = duel(
                side(pokemon(100), List.of()),
                side(pokemon(100), List.of()));

        AttackResolution res = calculator.compute(state, attack("Knock Back"), List.of());

        assertThat(res.needsForcedSwitch()).isFalse();
    }

    // ── Deck search: DeckSearchEffect ──────────────────────────────────────────

    @Test
    @DisplayName("Nasty Plot: dispara deck-search de 1 carta cualquiera hacia la mano")
    void nastyPlot_triggersDeckSearchToHand() {
        GameState state = duel(
                side(pokemon(100), List.of()),
                side(pokemon(100), List.of()));

        AttackResolution res = calculator.compute(state, attack("Nasty Plot"), List.of());

        DeckSearchSpec spec = res.pendingDeckSearch();
        assertThat(spec).as("Nasty Plot debe pausar para buscar en el mazo").isNotNull();
        assertThat(spec.maxCount()).isEqualTo(1);
        assertThat(spec.destination()).isEqualTo(SearchDestination.HAND);
        assertThat(spec.filter()).isInstanceOf(CardFilter.Any.class);
        assertThat(res.needsForcedSwitch()).isFalse();
    }

    // ── Helpers ────────────────────────────────────────────────────────────────

    private static CardInPlay pokemon(int hp) {
        return CardInPlay.builder()
                .card(Card.builder().hp(hp).elementType(ElementType.COLORLESS).build())
                .build();
    }

    private static PlayerState side(CardInPlay active, List<CardInPlay> bench) {
        return PlayerState.builder()
                .activePokemon(active)
                .bench(new ArrayList<>(bench))
                .deckPile(new ArrayDeque<>())
                .discardPile(new ArrayList<>())
                .hand(new ArrayList<>())
                .build();
    }

    private static GameState duel(PlayerState attackerSide, PlayerState defenderSide) {
        Map<Player, PlayerState> players = new EnumMap<>(Player.class);
        players.put(Player.ONE, attackerSide);
        players.put(Player.TWO, defenderSide);
        return GameState.builder().currentPlayer(Player.ONE).players(players).build();
    }

    private static Attack attack(String name) {
        return Attack.builder().name(name).baseDamage(0).energyCost(List.of()).build();
    }
}
