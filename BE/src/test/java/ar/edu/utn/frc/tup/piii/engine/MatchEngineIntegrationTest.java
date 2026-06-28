package ar.edu.utn.frc.tup.piii.engine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.mockito.Mockito.mock;

import ar.edu.utn.frc.tup.piii.engine.action.AttackAction;
import ar.edu.utn.frc.tup.piii.engine.action.EndTurnAction;
import ar.edu.utn.frc.tup.piii.engine.action.EvolveAction;
import ar.edu.utn.frc.tup.piii.engine.action.PromoteAction;
import ar.edu.utn.frc.tup.piii.engine.action.TakePrizeAction;
import ar.edu.utn.frc.tup.piii.engine.action.ValidationResult;
import ar.edu.utn.frc.tup.piii.engine.attack.AttackProcessor;
import ar.edu.utn.frc.tup.piii.engine.attack.DefaultAttackProcessor;
import ar.edu.utn.frc.tup.piii.engine.damage.AttackHandler;
import ar.edu.utn.frc.tup.piii.engine.damage.DefaultAttackPipeline;
import ar.edu.utn.frc.tup.piii.engine.damage.DefaultDamageCalculator;
import ar.edu.utn.frc.tup.piii.engine.damage.DamageCalculator;
import ar.edu.utn.frc.tup.piii.engine.damage.handler.AttackPrerequisitesHandler;
import ar.edu.utn.frc.tup.piii.engine.damage.handler.AttackerSelectionsHandler;
import ar.edu.utn.frc.tup.piii.engine.damage.handler.CalculateDamageHandler;
import ar.edu.utn.frc.tup.piii.engine.damage.handler.CancelModifiersHandler;
import ar.edu.utn.frc.tup.piii.engine.damage.handler.ConfusionCheckHandler;
import ar.edu.utn.frc.tup.piii.engine.damage.handler.PostDamageEffectsHandler;
import ar.edu.utn.frc.tup.piii.engine.damage.handler.ValidateEnergyHandler;
import ar.edu.utn.frc.tup.piii.engine.effect.AbilityEffectRegistry;
import ar.edu.utn.frc.tup.piii.engine.effect.AttackEffectRegistry;
import ar.edu.utn.frc.tup.piii.engine.effect.DeckShuffler;
import ar.edu.utn.frc.tup.piii.engine.effect.ability.passive.PassiveAbilityRegistry;
import ar.edu.utn.frc.tup.piii.engine.effect.TrainerEffectExecutor;
import ar.edu.utn.frc.tup.piii.engine.event.DefaultMatchEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEvent;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEventListener;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.event.MatchFinishedEvent;
import ar.edu.utn.frc.tup.piii.engine.knockout.DefaultKnockoutResolver;
import ar.edu.utn.frc.tup.piii.engine.knockout.KnockoutResolver;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Attack;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.CardType;
import ar.edu.utn.frc.tup.piii.engine.model.card.ElementType;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.MatchState;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import ar.edu.utn.frc.tup.piii.engine.model.state.TurnPhase;
import ar.edu.utn.frc.tup.piii.engine.model.status.StatusCondition;
import ar.edu.utn.frc.tup.piii.engine.status.CoinFlipper;
import ar.edu.utn.frc.tup.piii.engine.status.DefaultStatusEffectManager;
import ar.edu.utn.frc.tup.piii.engine.turn.DefaultTurnManager;
import ar.edu.utn.frc.tup.piii.engine.turn.TurnManager;
import ar.edu.utn.frc.tup.piii.engine.validation.DefaultRuleValidator;
import ar.edu.utn.frc.tup.piii.engine.validation.RuleValidator;
import ar.edu.utn.frc.tup.piii.engine.victory.DefaultVictoryConditionChecker;
import ar.edu.utn.frc.tup.piii.engine.victory.VictoryConditionChecker;
import ar.edu.utn.frc.tup.piii.engine.victory.VictoryReason;
import ar.edu.utn.frc.tup.piii.engine.victory.VictoryResult;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Prueba de integración determinista del ciclo completo de un partido Pokémon TCG
 * a través de la fachada {@link DefaultGameEngine} — sin Spring, REST ni WebSocket.
 *
 * <p>Valida la integración de:
 * {@link DefaultRuleValidator}, {@link DefaultDamageCalculator}/{@link DefaultAttackPipeline},
 * {@link DefaultStatusEffectManager}, {@link DefaultTurnManager},
 * {@link DefaultKnockoutResolver} y {@link DefaultVictoryConditionChecker}.</p>
 *
 * <p>Las acciones soportadas por el motor actualmente son únicamente
 * {@code AttackAction}, {@code EndTurnAction} y {@code PlayTrainerAction}.
 * El setup del tablero (bench, energías, premios) se construye directamente sobre
 * {@link GameState}/{@link PlayerState}/{@link CardInPlay} ya que las acciones
 * {@code PlaceBasicAction}, {@code AttachEnergyAction} y {@code RetreatAction}
 * devuelven {@code ValidationResult.invalid} con "not yet supported".</p>
 *
 * <p>Criterios de aceptación cubiertos (issue #66 / RF-01):
 * <ul>
 *   <li>RF-01a — setup inicial: ambos jugadores con Activo + Banca + Premios.</li>
 *   <li>RF-01b — excepción primer turno: el jugador inicial no puede atacar en turno 1.</li>
 *   <li>RF-01c — ataque con debilidad x2 aplicada por el pipeline.</li>
 *   <li>RF-01e — condición de estado (ENVENENADO) procesada entre turnos.</li>
 *   <li>RF-01d — KO, toma de premio y reemplazo del Activo.</li>
 *   <li>RF-01f — condición de victoria PRIZES_DEPLETED detectada por el motor.</li>
 * </ul>
 * </p>
 */
@Tag("integration")
@DisplayName("RF-01 — MatchEngine: integración completa de partida determinista")
class MatchEngineIntegrationTest {

    // ====================================================================
    // Constantes del escenario
    // ====================================================================

    private static final PassiveAbilityRegistry NO_PASSIVES = new PassiveAbilityRegistry(Map.of());

    /** HP del Pokémon Fuego (atacante en turno 2+). Suficiente para sobrevivir el test. */
    private static final int FIRE_HP = 120;

    /** HP del Pokémon Agua (defensor débil a Fuego). Lo suficientemente bajo para ser KO en un golpe con x2. */
    private static final int WATER_HP = 60;

    /** Daño base del ataque Fuego. Con debilidad x2 sobre WATER: 40 × 2 = 80 ≥ 60 → KO. */
    private static final int BASE_DAMAGE_FIRE = 40;

    /** HP del segundo Pokémon Agua (para la banca de P2). */
    private static final int WATER_BENCH_HP = 80;

    /** Premios iniciales de P1 (los irá tomando al hacer KO). */
    private static final int INITIAL_PRIZES = 3;

    // ====================================================================
    // Motor y dependencias
    // ====================================================================

    private GameEngine engine;
    private DefaultStatusEffectManager statusEffectManager;
    private TurnManager turnManager;

    @BeforeEach
    void setUp() {
        // El CoinFlipper siempre devuelve cara (true): en este escenario
        // ENVENENADO no usa moneda, y el test de QUEMADO/DORMIDO no aparece aquí.
        CoinFlipper alwaysHeads = () -> true;

        AttackEffectRegistry noEffects = new AttackEffectRegistry(Map.of());
        statusEffectManager = new DefaultStatusEffectManager(alwaysHeads);

        List<AttackHandler> handlers = List.of(
                new ValidateEnergyHandler(),
                new ConfusionCheckHandler(alwaysHeads),
                new AttackerSelectionsHandler(noEffects),
                new AttackPrerequisitesHandler(statusEffectManager),
                new CancelModifiersHandler(noEffects),
                new CalculateDamageHandler(NO_PASSIVES),
                new PostDamageEffectsHandler(noEffects));

        DamageCalculator damageCalculator =
                new DefaultDamageCalculator(new DefaultAttackPipeline(handlers));
        KnockoutResolver knockoutResolver = new DefaultKnockoutResolver();
        VictoryConditionChecker victoryChecker = new DefaultVictoryConditionChecker();
        MatchEventPublisher eventPublisher = new DefaultMatchEventPublisher();
        turnManager =
                new DefaultTurnManager(statusEffectManager, knockoutResolver, victoryChecker, eventPublisher);
        TrainerEffectExecutor trainerExecutor = mock(TrainerEffectExecutor.class);
        RuleValidator ruleValidator = new DefaultRuleValidator(NO_PASSIVES);
        AttackProcessor attackProcessor =
                new DefaultAttackProcessor(
                        damageCalculator, knockoutResolver, victoryChecker, eventPublisher,
                        NO_PASSIVES, alwaysHeads);

        SuddenDeathBoardResetter boardResetter = mock(SuddenDeathBoardResetter.class);
        engine = new DefaultGameEngine(
                ruleValidator, attackProcessor, trainerExecutor,
                new AbilityEffectRegistry(Map.of()),
                turnManager, victoryChecker, eventPublisher, knockoutResolver, boardResetter,
                mock(DeckShuffler.class), NO_PASSIVES);
    }

    // ====================================================================
    // Construcción del GameState
    // ====================================================================

    /**
     * Construye el estado inicial del partido:
     * - P1 (Fuego, empieza): Activo FIRE, Banca con 1 Pokémon, {@code INITIAL_PRIZES} premios.
     * - P2: Activo WATER (débil a Fuego), Banca con WATER_BENCH, {@code INITIAL_PRIZES} premios.
     * Fase ATTACK del turno 1, para poder probar la excepción RF-01b inmediatamente.
     */
    private GameState buildInitialState(
            CardInPlay p1Active,
            CardInPlay p2Active,
            CardInPlay p2BenchCard) {

        // Premios: cartas simples reutilizadas como prize tokens
        List<Card> p1Prizes = new ArrayList<>();
        for (int i = 0; i < INITIAL_PRIZES; i++) {
            p1Prizes.add(prizeCard("p1-prize-" + i));
        }
        List<Card> p2Prizes = new ArrayList<>();
        for (int i = 0; i < INITIAL_PRIZES; i++) {
            p2Prizes.add(prizeCard("p2-prize-" + i));
        }

        PlayerState p1State = PlayerState.builder()
                .activePokemon(p1Active)
                .bench(new ArrayList<>(List.of(buildWaterPokemon("p1-bench-001", WATER_BENCH_HP))))
                .prizeCards(p1Prizes)
                .hand(new ArrayList<>())
                .discardPile(new ArrayList<>())
                .deckPile(new ArrayDeque<>())
                .build();

        List<CardInPlay> p2Bench = new ArrayList<>();
        if (p2BenchCard != null) {
            p2Bench.add(p2BenchCard);
        }

        PlayerState p2State = PlayerState.builder()
                .activePokemon(p2Active)
                .bench(p2Bench)
                .prizeCards(p2Prizes)
                .hand(new ArrayList<>())
                .discardPile(new ArrayList<>())
                .deckPile(new ArrayDeque<>())
                .build();

        Map<Player, PlayerState> players = new EnumMap<>(Player.class);
        players.put(Player.ONE, p1State);
        players.put(Player.TWO, p2State);

        return GameState.builder()
                .matchState(MatchState.ACTIVE)
                .currentPlayer(Player.ONE)
                .startingPlayer(Player.ONE)
                .turnNumber(1)
                .currentPhase(TurnPhase.ATTACK)
                .players(players)
                .build();
    }

    // ====================================================================
    // RF-01a — Setup inicial
    // ====================================================================

    @Nested
    @DisplayName("RF-01a — Setup inicial: ambos jugadores con Activo, Banca y Premios")
    class InitialSetupTest {

        @Test
        @DisplayName("RF-01a — el estado inicial tiene Activo, Banca y Premios para ambos jugadores")
        void initialState_should_haveActiveBenchAndPrizesForBothPlayers() {
            CardInPlay p1Active = fireActive();
            CardInPlay p2Active = waterActive();
            CardInPlay p2Bench = waterBench();

            GameState state = buildInitialState(p1Active, p2Active, p2Bench);

            assertThat(state.getPlayers()).as("Ambos jugadores deben estar presentes").hasSize(2);

            PlayerState p1 = state.getPlayers().get(Player.ONE);
            PlayerState p2 = state.getPlayers().get(Player.TWO);

            assertThat(p1.getActivePokemon()).as("P1 tiene Activo").isNotNull();
            assertThat(p2.getActivePokemon()).as("P2 tiene Activo").isNotNull();
            assertThat(p1.getBench()).as("P1 tiene Banca").isNotEmpty();
            assertThat(p2.getBench()).as("P2 tiene Banca").isNotEmpty();
            assertThat(p1.getPrizeCards()).as("P1 tiene premios").hasSize(INITIAL_PRIZES);
            assertThat(p2.getPrizeCards()).as("P2 tiene premios").hasSize(INITIAL_PRIZES);
        }
    }

    // ====================================================================
    // RF-01b — Excepción primer turno: no puede atacar
    // ====================================================================

    @Nested
    @DisplayName("RF-01b — Excepción primer turno: el jugador inicial no puede atacar")
    class FirstTurnExceptionTest {

        @Test
        @DisplayName("RF-01b — AttackAction en turno 1 del jugador inicial devuelve ValidationResult inválido")
        void play_should_rejectAttack_when_startingPlayerOnTurnOne() {
            CardInPlay p1Active = fireActive();
            CardInPlay p2Active = waterActive();
            GameState state = buildInitialState(p1Active, p2Active, waterBench());

            // RF-01b: turno 1, fase ATTACK, jugador inicial → debe rechazar
            Attack fireSpin = fireAttack();
            AttackAction attackAction = new AttackAction(Player.ONE, fireSpin);

            ValidationResult result = engine.play(state, attackAction);

            // RF-01b: "El jugador que empieza no puede atacar en su primer turno."
            assertThat(result.valid())
                    .as("RF-01b: el jugador inicial no puede atacar en turno 1")
                    .isFalse();
            assertThat(result.errorMessage())
                    .as("RF-01b: el mensaje de error debe estar presente")
                    .isNotBlank();

            // El estado no fue mutado — los contadores de daño deben seguir en 0
            assertThat(p2Active.getDamageCounters())
                    .as("RF-01b: el defensor no recibe daño cuando el ataque es rechazado")
                    .isZero();
        }

        @Test
        @DisplayName("RF-01b — el jugador inicial NO roba en su turno 1, pero un turno normal SÍ roba")
        void startTurn_should_skipDrawForStarterOnTurnOne_butDrawOtherwise() {
            // Caso A — jugador inicial en turno 1: TurnManager.startTurn entra a la fase
            // DRAW y DrawState.onEnter aplica la excepción RF-01b (no roba).
            GameState starterTurnOne = buildDrawPhaseState(Player.ONE, 1, 2);
            PlayerState starter = starterTurnOne.getPlayers().get(Player.ONE);
            int starterHandBefore = starter.getHand().size();
            int starterDeckBefore = starter.getDeckPile().size();

            turnManager.startTurn(starterTurnOne);

            assertAll("RF-01b: el jugador inicial omite el robo en su turno 1",
                    () -> assertThat(starter.getHand())
                            .as("no robó: la mano queda igual")
                            .hasSize(starterHandBefore),
                    () -> assertThat(starter.getDeckPile())
                            .as("no robó: el mazo queda igual")
                            .hasSize(starterDeckBefore),
                    () -> assertThat(starterTurnOne.getCurrentPhase())
                            .as("startTurn dejó la partida en fase DRAW")
                            .isEqualTo(TurnPhase.DRAW));

            // Caso B (contraste) — turno 2: el robo es obligatorio. Sin este caso, el
            // test anterior podría pasar aunque el motor nunca robara en ningún turno.
            GameState normalTurn = buildDrawPhaseState(Player.ONE, 2, 2);
            PlayerState drawer = normalTurn.getPlayers().get(Player.ONE);
            int drawerHandBefore = drawer.getHand().size();
            int drawerDeckBefore = drawer.getDeckPile().size();

            turnManager.startTurn(normalTurn);

            assertAll("RF-01b: en un turno normal el robo obligatorio mueve 1 carta del mazo a la mano",
                    () -> assertThat(drawer.getHand())
                            .as("robó exactamente 1 carta")
                            .hasSize(drawerHandBefore + 1),
                    () -> assertThat(drawer.getDeckPile())
                            .as("el mazo bajó exactamente 1 carta")
                            .hasSize(drawerDeckBefore - 1));
        }
    }

    // ====================================================================
    // RF-01c — Ataque con debilidad x2 aplicada por el pipeline
    // ====================================================================

    @Nested
    @DisplayName("RF-01c — Ataque con debilidad x2 (Fuego vs Agua)")
    class WeaknessAttackTest {

        @Test
        @DisplayName("RF-01c — el daño del pipeline aplica debilidad x2 sobre el defensor Agua")
        void play_should_applyWeaknessDoubleMultiplier_when_defenderIsWeakToAttacker() {
            // Turno 2: P1 puede atacar (ya no es su primer turno ni el jugador inicial bloqueado)
            CardInPlay p1Active = fireActive();
            CardInPlay p2Active = waterActive();

            GameState state = buildStateForTurn2Attack(p1Active, p2Active, waterBench());

            Attack fireSpin = fireAttack();
            AttackAction attackAction = new AttackAction(Player.ONE, fireSpin);

            // Act
            ValidationResult result = engine.play(state, attackAction);

            // Assert: el ataque fue válido y el daño refleja x2 por debilidad
            // BASE_DAMAGE_FIRE=40, debilidad x2 → 80 HP = 8 contadores
            assertThat(result.valid()).as("RF-01c: el ataque es válido en turno 2").isTrue();
            assertThat(p2Active.getDamageCounters())
                    .as("RF-01c: 40 base × 2 debilidad = 80 HP = 8 contadores sobre el defensor Agua")
                    .isEqualTo(8);
        }
    }

    // ====================================================================
    // RF-01e — Condición ENVENENADO procesada entre turnos
    // ====================================================================

    @Nested
    @DisplayName("RF-01e — ENVENENADO procesado entre turnos")
    class StatusConditionBetweenTurnsTest {

        @Test
        @DisplayName("RF-01e — ENVENENADO agrega 1 contador de daño en endTurn sin lanzar moneda")
        void endTurn_should_addOneDamageCounter_when_activePokemonIsPoisoned() {
            // Configuramos P1 con su Activo ENVENENADO
            CardInPlay p1PoisonedActive = buildPoisonedFirePokemon();
            CardInPlay p2Active = waterActive();

            GameState state = buildStateForTurn2Attack(p1PoisonedActive, p2Active, waterBench());
            // engine.endTurn() transiciona internamente a BETWEEN_TURNS (vía TurnManager.endTurn)
            // y ahí StatusEffectManager.processBetweenTurns aplica el veneno — no lo seteamos a mano.

            // Registramos el estado antes
            int damageCountersBefore = p1PoisonedActive.getDamageCounters();

            // endTurn procesa condiciones entre turnos (RF-01e)
            engine.endTurn(state);

            // RF-01e: ENVENENADO → 1 contador de daño automático
            assertThat(p1PoisonedActive.getDamageCounters())
                    .as("RF-01e: ENVENENADO agrega 1 contador de daño entre turnos")
                    .isEqualTo(damageCountersBefore + 1);

            // La condición ENVENENADO se mantiene (no se cura automáticamente)
            assertThat(p1PoisonedActive.getConditions())
                    .as("RF-01e: ENVENENADO persiste después del between-turns")
                    .contains(StatusCondition.ENVENENADO);
        }
    }

    // ====================================================================
    // RF-01d — KO, toma de premio y reemplazo del Activo
    // ====================================================================

    @Nested
    @DisplayName("RF-01d/RF-01f — KO del Activo: descarte, premio tomado, reemplazo pendiente")
    class KnockoutAndPrizeTest {

        @Test
        @DisplayName("RF-01d — un ataque letal envía al defensor al descarte, P1 toma un premio, P2 queda con reemplazo pendiente")
        void play_should_knockOutDefender_when_damageSurpassesHp() {
            // Turno 2: P1 ataca con Fuego a un Pokémon Agua (60 HP).
            // 40 base × 2 debilidad = 80 ≥ 60 → KO.
            CardInPlay p1Active = fireActive();
            CardInPlay p2Active = waterActive(); // 60 HP, debilidad Fuego
            CardInPlay p2BenchCard = waterBench(); // Banca para que P2 pueda reemplazar

            GameState state = buildStateForTurn2Attack(p1Active, p2Active, p2BenchCard);

            PlayerState p1 = state.getPlayers().get(Player.ONE);
            PlayerState p2 = state.getPlayers().get(Player.TWO);

            int p1PrizesBefore = p1.getPrizeCards().size();
            int p1HandBefore = p1.getHand().size();

            Attack fireSpin = fireAttack();
            AttackAction attackAction = new AttackAction(Player.ONE, fireSpin);

            // Act
            ValidationResult result = engine.play(state, attackAction);

            // Assert: el ataque fue ejecutado
            assertThat(result.valid()).as("RF-01d: el ataque letal es válido").isTrue();

            // RF-01d: el Activo de P2 fue a la pila de descarte
            assertThat(p2.getActivePokemon())
                    .as("RF-01d: el Activo de P2 es null (fue KO)")
                    .isNull();
            assertThat(p2.getDiscardPile())
                    .as("RF-01d: el Pokémon KO fue al descarte de P2")
                    .contains(p2Active.getCard());

            // #409 — el premio queda pendiente; el atacante todavía no lo movió.
            assertThat(state.getPendingPrizeSelections())
                    .as("#409: el premio queda en la pila esperando TakePrize")
                    .isEqualTo(1);
            assertThat(p1.getPrizeCards())
                    .as("#409: la pila de premios sigue intacta")
                    .hasSize(p1PrizesBefore);

            // ---- TakePrize: el atacante elige su carta de premio (#409) ----
            engine.play(state, new TakePrizeAction(Player.ONE, 0));
            assertThat(p1.getPrizeCards())
                    .as("RF-01f: P1 tomó un premio tras el KO")
                    .hasSize(p1PrizesBefore - 1);
            assertThat(p1.getHand())
                    .as("RF-01f: la carta de premio fue a la mano de P1")
                    .hasSize(p1HandBefore + 1);

            // RF-01d/#407: P2 tiene Banca → AWAIT_REPLACEMENT pide al rival promover.
            assertThat(p2.getBench())
                    .as("RF-01d: la Banca de P2 conserva su Pokémon (pendiente de promoción)")
                    .contains(p2BenchCard);
            assertThat(state.getCurrentPhase())
                    .as("#407: la pausa entra en AWAIT_REPLACEMENT tras drenar AWAIT_PRIZE_SELECTION")
                    .isEqualTo(TurnPhase.AWAIT_REPLACEMENT);

            // ---- Promoción vía PromoteAction (#407) ----
            engine.play(state, new PromoteAction(Player.TWO, 0));

            assertThat(p2.getActivePokemon())
                    .as("RF-01d: el Pokémon de Banca fue promovido como nuevo Activo de P2")
                    .isSameAs(p2BenchCard);
            assertThat(p2.getBench())
                    .as("RF-01d: la Banca de P2 está vacía tras la promoción")
                    .isEmpty();
        }
    }

    // ====================================================================
    // RF-01f — Condición de victoria PRIZES_DEPLETED
    // ====================================================================

    @Nested
    @DisplayName("RF-01f — Victoria por PRIZES_DEPLETED: P1 toma todos sus premios")
    class VictoryConditionTest {

        @Test
        @DisplayName("RF-01f — checkVictory retorna PRIZES_DEPLETED y ganador P1 cuando su pila de premios está vacía")
        void checkVictory_should_returnPrizesDepletedWithWinnerOne_when_p1HasNoPrizesLeft() {
            // Armamos un estado donde P1 ya NO tiene premios → victoria inmediata
            CardInPlay p1Active = fireActive();
            CardInPlay p2Active = waterActive();

            PlayerState p1State = PlayerState.builder()
                    .activePokemon(p1Active)
                    .bench(new ArrayList<>())
                    .prizeCards(new ArrayList<>()) // sin premios → ganó
                    .hand(new ArrayList<>())
                    .discardPile(new ArrayList<>())
                    .deckPile(new ArrayDeque<>())
                    .build();

            PlayerState p2State = PlayerState.builder()
                    .activePokemon(p2Active)
                    .bench(benchWith(waterBench()))
                    .prizeCards(prizesOf(INITIAL_PRIZES, "p2"))
                    .hand(new ArrayList<>())
                    .discardPile(new ArrayList<>())
                    .deckPile(new ArrayDeque<>())
                    .build();

            Map<Player, PlayerState> players = new EnumMap<>(Player.class);
            players.put(Player.ONE, p1State);
            players.put(Player.TWO, p2State);

            GameState state = GameState.builder()
                    .matchState(MatchState.ACTIVE)
                    .currentPlayer(Player.ONE)
                    .startingPlayer(Player.ONE)
                    .turnNumber(4)
                    .currentPhase(TurnPhase.MAIN)
                    .players(players)
                    .build();

            // Act — RF-01f: checkVictory
            Optional<VictoryResult> victory = engine.checkVictory(state);

            // Assert
            assertThat(victory).as("RF-01f: hay un resultado de victoria").isPresent();
            assertThat(victory.get().winner())
                    .as("RF-01f: P1 es el ganador por PRIZES_DEPLETED")
                    .isEqualTo(Player.ONE);
            assertThat(victory.get().reason())
                    .as("RF-01f: la razón es PRIZES_DEPLETED")
                    .isEqualTo(VictoryReason.PRIZES_DEPLETED);
        }

        @Test
        @DisplayName("RF-01f — el estado pasa a FINISHED en endTurn cuando P2 queda sin Pokémon")
        void endTurn_should_setMatchStateToFinished_when_p2HasNoPokemonAfterKo() {
            // P1 ataca con 40 × 2 = 80 → KO del Activo de P2.
            // P2 no tiene banca → OPPONENT_NO_POKEMON → FINISHED.
            CardInPlay p1Active = fireActive();
            CardInPlay p2Active = waterActive(); // 60 HP, se va a KO

            PlayerState p1State = PlayerState.builder()
                    .activePokemon(p1Active)
                    .bench(new ArrayList<>())
                    .prizeCards(prizesOf(1, "p1"))
                    .hand(new ArrayList<>())
                    .discardPile(new ArrayList<>())
                    .deckPile(new ArrayDeque<>())
                    .build();

            PlayerState p2State = PlayerState.builder()
                    .activePokemon(p2Active)
                    .bench(new ArrayList<>()) // sin Banca → FINISHED tras KO
                    .prizeCards(prizesOf(INITIAL_PRIZES, "p2"))
                    .hand(new ArrayList<>())
                    .discardPile(new ArrayList<>())
                    .deckPile(new ArrayDeque<>())
                    .build();

            Map<Player, PlayerState> players = new EnumMap<>(Player.class);
            players.put(Player.ONE, p1State);
            players.put(Player.TWO, p2State);

            GameState state = GameState.builder()
                    .matchState(MatchState.ACTIVE)
                    .currentPlayer(Player.ONE)
                    .startingPlayer(Player.ONE)
                    .turnNumber(2)
                    .currentPhase(TurnPhase.ATTACK)
                    .players(players)
                    .build();

            // Act: P1 ataca → KO de P2
            Attack fireSpin = fireAttack();
            ValidationResult attackResult = engine.play(state, new AttackAction(Player.ONE, fireSpin));
            assertThat(attackResult.valid()).as("El ataque letal es válido").isTrue();

            // P2 no tiene banca → al llamar endTurn, el BetweenTurnsState resuelve KO+victoria
            engine.endTurn(state);

            assertThat(state.getMatchState())
                    .as("RF-01f: la partida termina con FINISHED cuando P2 no tiene Pokémon")
                    .isEqualTo(MatchState.FINISHED);

            Optional<VictoryResult> victory = engine.checkVictory(state);
            assertThat(victory).as("RF-01f: hay resultado de victoria").isPresent();
        }
    }

    // ====================================================================
    // RF-01f — Flujo narrativo completo: partida de 3 premios
    // ====================================================================

    @Nested
    @DisplayName("RF-01f — Flujo completo: P1 barre 3 premios y gana por PRIZES_DEPLETED")
    class FullMatchNarrativeTest {

        /**
         * Escenario determinista: P1 (Fuego) tiene exactamente 3 premios.
         * P2 (Agua, débil a Fuego) tiene 3 Pokémon en banca además del Activo.
         * P1 hace KO al Activo de P2 en cada turno, toma un premio y gana cuando
         * se queda sin premios (RF-01f PRIZES_DEPLETED).
         */
        @Test
        @DisplayName("RF-01f — P1 toma 3 premios consecutivos y el motor reporta victoria")
        @SuppressWarnings("PMD.NcssCount")
        void fullMatch_should_endWithP1WinningByPrizesDepletion_when_consecutiveKOs() {
            CardInPlay p1Active = fireActive();

            // P2 tiene Activo + 3 en Banca. Después de 3 KOs sin tomarlos todos,
            // P1 agota sus 3 premios.
            CardInPlay p2ActiveFirst = buildWaterPokemon("p2-active-1", WATER_HP);
            CardInPlay p2Bench1 = buildWaterPokemon("p2-bench-1", WATER_BENCH_HP);
            CardInPlay p2Bench2 = buildWaterPokemon("p2-bench-2", WATER_BENCH_HP);
            CardInPlay p2Bench3 = buildWaterPokemon("p2-bench-3", WATER_BENCH_HP);

            List<CardInPlay> p2BenchList = new ArrayList<>(List.of(p2Bench1, p2Bench2, p2Bench3));

            PlayerState p1State = PlayerState.builder()
                    .activePokemon(p1Active)
                    .bench(new ArrayList<>())
                    .prizeCards(prizesOf(INITIAL_PRIZES, "p1"))
                    .hand(new ArrayList<>())
                    .discardPile(new ArrayList<>())
                    .deckPile(new ArrayDeque<>())
                    .build();

            PlayerState p2State = PlayerState.builder()
                    .activePokemon(p2ActiveFirst)
                    .bench(p2BenchList)
                    .prizeCards(prizesOf(INITIAL_PRIZES, "p2"))
                    .hand(new ArrayList<>())
                    .discardPile(new ArrayList<>())
                    .deckPile(new ArrayDeque<>())
                    .build();

            Map<Player, PlayerState> players = new EnumMap<>(Player.class);
            players.put(Player.ONE, p1State);
            players.put(Player.TWO, p2State);

            GameState state = GameState.builder()
                    .matchState(MatchState.ACTIVE)
                    .currentPlayer(Player.ONE)
                    .startingPlayer(Player.ONE)
                    .turnNumber(2)
                    .currentPhase(TurnPhase.ATTACK)
                    .players(players)
                    .build();

            Attack fireSpin = fireAttack();

            // ---- KO #1: P1 ataca → AWAIT_PRIZE_SELECTION → TakePrize → AWAIT_REPLACEMENT
            //              → Promote → arranca turno de P2.
            ValidationResult ko1Result = engine.play(state, new AttackAction(Player.ONE, fireSpin));
            assertThat(ko1Result.valid()).as("KO #1 — ataque válido").isTrue();
            engine.play(state, new TakePrizeAction(Player.ONE, 0));
            assertThat(p1State.getPrizeCards()).as("KO #1 — P1 tiene 2 premios restantes").hasSize(2);
            engine.play(state, new PromoteAction(Player.TWO, 0)); // promueve p2Bench1
            assertThat(p2State.getActivePokemon()).as("KO #1 — p2Bench1 promovido").isSameAs(p2Bench1);

            // Manual flip a turno de P1 para forzar el siguiente ataque (la lógica de
            // turno del rival no es lo que estamos testeando acá).
            state.setCurrentPlayer(Player.ONE);
            state.setCurrentPhase(TurnPhase.ATTACK);
            state.setTurnNumber(4);

            // ---- KO #2 ----
            ValidationResult ko2Result = engine.play(state, new AttackAction(Player.ONE, fireSpin));
            assertThat(ko2Result.valid()).as("KO #2 — ataque válido").isTrue();
            engine.play(state, new TakePrizeAction(Player.ONE, 0));
            assertThat(p1State.getPrizeCards()).as("KO #2 — P1 tiene 1 premio restante").hasSize(1);
            engine.play(state, new PromoteAction(Player.TWO, 0)); // promueve p2Bench2
            assertThat(p2State.getActivePokemon()).as("KO #2 — p2Bench2 promovido").isSameAs(p2Bench2);

            state.setCurrentPlayer(Player.ONE);
            state.setCurrentPhase(TurnPhase.ATTACK);
            state.setTurnNumber(6);

            // ---- KO #3: P1 ataca y al tomar el premio queda sin premios → PRIZES_DEPLETED.
            ValidationResult ko3Result = engine.play(state, new AttackAction(Player.ONE, fireSpin));
            assertThat(ko3Result.valid()).as("KO #3 — ataque válido").isTrue();
            engine.play(state, new TakePrizeAction(Player.ONE, 0));

            // RF-01f: P1 ya no tiene premios → victoria
            assertThat(p1State.getPrizeCards())
                    .as("RF-01f: P1 no tiene más premios (PRIZES_DEPLETED)")
                    .isEmpty();

            Optional<VictoryResult> victory = engine.checkVictory(state);
            assertThat(victory).as("RF-01f: hay resultado de victoria").isPresent();
            assertThat(victory.get().winner()).as("RF-01f: P1 es el ganador").isEqualTo(Player.ONE);
            assertThat(victory.get().reason())
                    .as("RF-01f: razón PRIZES_DEPLETED")
                    .isEqualTo(VictoryReason.PRIZES_DEPLETED);
        }
    }

    // ====================================================================
    // Issue #391 — el engine debe permitir atacar desde MAIN
    // ====================================================================

    /**
     * Regresión para #391. Los tests anteriores hardcodean {@code currentPhase=ATTACK}
     * y por eso no exponen que en una partida real el turno arranca en MAIN y nada
     * avanza la fase hasta ATTACK. Estos tests reproducen el shape real (fase MAIN
     * post-{@code startTurn}) y verifican que el engine resuelve el ataque y que un
     * rechazo del validator NO mute el estado.
     */
    @Nested
    @DisplayName("#391 — el engine debe permitir atacar desde MAIN (auto-avance a ATTACK)")
    class MainToAttackAutoAdvanceTest {

        @Test
        @DisplayName("#391 — AttackAction recibida en MAIN se valida y resuelve (no rechazada por fase)")
        void play_should_allowAttack_when_currentPhaseIsMain_andNotFirstTurnOfStarter() {
            CardInPlay p1Active = fireActive();
            CardInPlay p2Active = waterActive();
            GameState state = buildStateAtMain(p1Active, p2Active, waterBench(), 2);

            AttackAction attackAction = new AttackAction(Player.ONE, fireAttack());

            ValidationResult result = engine.play(state, attackAction);

            assertThat(result.valid())
                    .as("#391: AttackAction desde MAIN debe ser válido (engine auto-avanza la fase)")
                    .isTrue();
            assertThat(p2Active.getDamageCounters())
                    .as("#391: el ataque se resolvió y aplicó daño al defensor")
                    .isPositive();
            // El end-state del turno (cierre automático + turno del rival) lo cubre
            // #406 en AttackEndsTurnAutoTest. Acá solo nos importa el invariante de
            // #391: validator + engine aceptan el ataque iniciado en MAIN.
        }

        @Test
        @DisplayName("#391 — rechazo por RF-01b (primer turno del inicial) NO mueve la fase de MAIN")
        void play_should_keepPhaseInMain_when_firstTurnRuleRejectsAttack() {
            CardInPlay p1Active = fireActive();
            CardInPlay p2Active = waterActive();
            GameState state = buildStateAtMain(p1Active, p2Active, waterBench(), 1);

            AttackAction attackAction = new AttackAction(Player.ONE, fireAttack());

            ValidationResult result = engine.play(state, attackAction);

            assertThat(result.valid())
                    .as("RF-01b: el inicial no puede atacar en su turno 1, incluso desde MAIN")
                    .isFalse();
            assertThat(state.getCurrentPhase())
                    .as("#391: si el validator rechaza, la fase NO debe auto-avanzar (estado intacto)")
                    .isEqualTo(TurnPhase.MAIN);
            assertThat(p2Active.getDamageCounters())
                    .as("RF-01b: no hubo daño al defensor")
                    .isZero();
        }

        /**
         * Construye un {@link GameState} con la fase actual en MAIN — reproduciendo
         * el shape real de un turno tras {@code engine.startTurn} (que avanza
         * DRAW→MAIN y se detiene). {@code startingPlayer} fijo en {@link Player#ONE}
         * para activar RF-01b cuando {@code turnNumber=1}.
         */
        private GameState buildStateAtMain(
                CardInPlay p1Active,
                CardInPlay p2Active,
                CardInPlay p2BenchCard,
                int turnNumber) {

            List<CardInPlay> p2BenchList = new ArrayList<>();
            if (p2BenchCard != null) {
                p2BenchList.add(p2BenchCard);
            }

            PlayerState p1State = PlayerState.builder()
                    .activePokemon(p1Active)
                    .bench(new ArrayList<>())
                    .prizeCards(prizesOf(INITIAL_PRIZES, "p1"))
                    .hand(new ArrayList<>())
                    .discardPile(new ArrayList<>())
                    .deckPile(new ArrayDeque<>())
                    .build();

            PlayerState p2State = PlayerState.builder()
                    .activePokemon(p2Active)
                    .bench(p2BenchList)
                    .prizeCards(prizesOf(INITIAL_PRIZES, "p2"))
                    .hand(new ArrayList<>())
                    .discardPile(new ArrayList<>())
                    .deckPile(new ArrayDeque<>())
                    .build();

            Map<Player, PlayerState> players = new EnumMap<>(Player.class);
            players.put(Player.ONE, p1State);
            players.put(Player.TWO, p2State);

            return GameState.builder()
                    .matchState(MatchState.ACTIVE)
                    .currentPlayer(Player.ONE)
                    .startingPlayer(Player.ONE)
                    .turnNumber(turnNumber)
                    .currentPhase(TurnPhase.MAIN)
                    .players(players)
                    .build();
        }
    }

    // ====================================================================
    // Issue #406 — atacar termina el turno automáticamente
    // ====================================================================

    /**
     * Regresión para #406. Atacar es la única vez por turno que el TCG real permite,
     * y el turno se cierra automáticamente tras resolverlo. Antes de este fix el motor
     * dejaba el estado en ATTACK y el jugador podía seguir mandando acciones hasta
     * despachar un {@code EndTurnAction} explícito.
     *
     * <p>El gap de "qué pasa si el ataque deja al rival sin activo y con banca" lo
     * cubre la issue #407 (selección de reemplazo de banca al caer el activo). En el
     * scope de #406 solo aseguramos el cierre + arranque del próximo turno.</p>
     */
    @Nested
    @DisplayName("#406 — atacar cierra el turno y arranca el del rival")
    class AttackEndsTurnAutoTest {

        @Test
        @DisplayName("#406 — un ataque válido pasa el turno al rival en fase MAIN con turnNumber++")
        void play_should_autoEndTurnAndStartOpponentTurn_when_attackResolves() {
            // Turno 2 P1 en MAIN. Defensor robusto: sobrevive el golpe (no KO),
            // así el flujo de cierre de turno no se cruza con el gap de #407.
            CardInPlay p1Active = fireActive();
            CardInPlay p2Active = sturdyDefender();
            GameState state = buildStateAtMain(p1Active, p2Active, waterBench(), 2);

            ValidationResult result = engine.play(state, new AttackAction(Player.ONE, fireAttack()));

            assertThat(result.valid())
                    .as("#406: el ataque fue válido")
                    .isTrue();
            assertThat(state.getCurrentPlayer())
                    .as("#406: tras el ataque el turno pasó al rival")
                    .isEqualTo(Player.TWO);
            assertThat(state.getCurrentPhase())
                    .as("#406: el rival arranca su turno en MAIN (post DRAW automático)")
                    .isEqualTo(TurnPhase.MAIN);
            assertThat(state.getTurnNumber())
                    .as("#406: el contador de turno avanzó a 3")
                    .isEqualTo(3);
        }

        @Test
        @DisplayName("#406 — un ataque RECHAZADO no cierra el turno (estado intacto)")
        void play_should_notEndTurn_when_attackIsRejected() {
            // Primer turno del jugador inicial — RF-01b rechaza el ataque.
            CardInPlay p1Active = fireActive();
            CardInPlay p2Active = sturdyDefender();
            GameState state = buildStateAtMain(p1Active, p2Active, waterBench(), 1);

            ValidationResult result = engine.play(state, new AttackAction(Player.ONE, fireAttack()));

            assertThat(result.valid()).isFalse();
            assertThat(state.getCurrentPlayer())
                    .as("#406: rechazo no debe pasar el turno")
                    .isEqualTo(Player.ONE);
            assertThat(state.getCurrentPhase())
                    .as("#406: rechazo no debe avanzar la fase")
                    .isEqualTo(TurnPhase.MAIN);
            assertThat(state.getTurnNumber())
                    .as("#406: rechazo no debe avanzar el contador de turno")
                    .isEqualTo(1);
        }

        /**
         * Pokémon defensor con HP alto y sin debilidad a Fuego — sobrevive el ataque
         * de {@code fireAttack()} sin KO. Mantiene el test aislado del flujo de KO
         * (que pertenece a #407).
         */
        private static CardInPlay sturdyDefender() {
            Card card = Card.builder()
                    .id("sturdy-001")
                    .name("Sturdy Defender")
                    .type(CardType.POKEMON_BASICO)
                    .elementType(ElementType.PSYCHIC)
                    .hp(100)
                    .weaknessType(ElementType.DARKNESS)
                    .resistanceType(null)
                    .retreatCost(1)
                    .attacks(List.of())
                    .build();
            return CardInPlay.builder()
                    .card(card)
                    .attachedEnergies(new ArrayList<>())
                    .conditions(new ArrayList<>())
                    .build();
        }

        private GameState buildStateAtMain(
                CardInPlay p1Active,
                CardInPlay p2Active,
                CardInPlay p2BenchCard,
                int turnNumber) {

            List<CardInPlay> p2BenchList = new ArrayList<>();
            if (p2BenchCard != null) {
                p2BenchList.add(p2BenchCard);
            }

            PlayerState p1State = PlayerState.builder()
                    .activePokemon(p1Active)
                    .bench(new ArrayList<>())
                    .prizeCards(prizesOf(INITIAL_PRIZES, "p1"))
                    .hand(new ArrayList<>())
                    .discardPile(new ArrayList<>())
                    .deckPile(new ArrayDeque<>(List.of(prizeCard("deck-p1-0"))))
                    .build();

            PlayerState p2State = PlayerState.builder()
                    .activePokemon(p2Active)
                    .bench(p2BenchList)
                    .prizeCards(prizesOf(INITIAL_PRIZES, "p2"))
                    .hand(new ArrayList<>())
                    .discardPile(new ArrayList<>())
                    .deckPile(new ArrayDeque<>(List.of(prizeCard("deck-p2-0"))))
                    .build();

            Map<Player, PlayerState> players = new EnumMap<>(Player.class);
            players.put(Player.ONE, p1State);
            players.put(Player.TWO, p2State);

            return GameState.builder()
                    .matchState(MatchState.ACTIVE)
                    .currentPlayer(Player.ONE)
                    .startingPlayer(Player.ONE)
                    .turnNumber(turnNumber)
                    .currentPhase(TurnPhase.MAIN)
                    .players(players)
                    .build();
        }
    }

    // ====================================================================
    // Issue #407 — AWAIT_REPLACEMENT y promoción tras KO
    // ====================================================================

    /**
     * Cubre el flujo end-to-end de #407. Un ataque que deja al rival sin Activo
     * pero con banca debe pausar el juego en {@link TurnPhase#AWAIT_REPLACEMENT}
     * hasta que ese jugador despache un {@link PromoteAction}; la promoción
     * dispara el cierre del turno paused por el atacante.
     *
     * <p>Cubre también el guard del validator: durante AWAIT_REPLACEMENT ninguna
     * otra acción se acepta, y el promoter debe ser el jugador KO'd (no el
     * turn-holder).</p>
     */
    @Nested
    @DisplayName("#407 — AWAIT_REPLACEMENT pausa el flujo hasta que el KO'd promueva")
    class AwaitReplacementFlowTest {

        @Test
        @DisplayName("#407/#409 — KO con banca pausa primero en AWAIT_PRIZE_SELECTION (#409 > AWAIT_REPLACEMENT)")
        void play_should_enterAwaitReplacement_when_attackKnocksOutActiveAndBenchRemains() {
            CardInPlay p1Active = fireActive();
            CardInPlay p2Active = waterActive();   // 60 HP, weakness FIRE → KO con 80 daño
            CardInPlay p2Bench = waterBench();     // 80 HP, sobrevive en banca

            GameState state = buildStateAtMain(p1Active, p2Active, p2Bench, 2);

            ValidationResult result = engine.play(state, new AttackAction(Player.ONE, fireAttack()));

            assertThat(result.valid()).as("el ataque fue válido").isTrue();
            // #409 — el flujo pausa primero en AWAIT_PRIZE_SELECTION (el atacante
            // elige su carta de premio). El reemplazo del rival (AWAIT_REPLACEMENT)
            // sigue después, sólo cuando la pila de premios se drene.
            assertThat(state.getCurrentPhase())
                    .as("#409: pausa en AWAIT_PRIZE_SELECTION primero")
                    .isEqualTo(TurnPhase.AWAIT_PRIZE_SELECTION);
            assertThat(state.getPendingPrizeSelections())
                    .as("#409: 1 premio pendiente de elegir")
                    .isEqualTo(1);
            assertThat(state.getPendingPromotions())
                    .as("#407: el rival ya queda registrado (se materializa al drenar #409)")
                    .containsExactly(Player.TWO);
            assertThat(state.getCurrentPlayer())
                    .as("durante la pausa el turno NO se transfiere")
                    .isEqualTo(Player.ONE);
            assertThat(state.getPlayers().get(Player.TWO).getActivePokemon())
                    .as("el activo del KO'd queda en null mientras se elige el reemplazo")
                    .isNull();
        }

        @Test
        @DisplayName("#407/#409 — TakePrize → Promote retoma el flujo y arranca el turno del rival")
        void play_should_resumeFlow_when_pendingPromotionIsResolved() {
            CardInPlay p1Active = fireActive();
            CardInPlay p2Active = waterActive();
            CardInPlay p2Bench = waterBench();
            GameState state = buildStateAtMain(p1Active, p2Active, p2Bench, 2);
            engine.play(state, new AttackAction(Player.ONE, fireAttack())); // → AWAIT_PRIZE_SELECTION

            ValidationResult prizeResult = engine.play(state, new TakePrizeAction(Player.ONE, 0));
            assertThat(prizeResult.valid()).as("#409: TakePrize válido").isTrue();
            assertThat(state.getCurrentPhase())
                    .as("#409 → #407: tras tomar el premio entramos a AWAIT_REPLACEMENT")
                    .isEqualTo(TurnPhase.AWAIT_REPLACEMENT);

            ValidationResult promoteResult =
                    engine.play(state, new PromoteAction(Player.TWO, 0));

            assertThat(promoteResult.valid())
                    .as("#407: el PromoteAction del jugador KO'd es válido")
                    .isTrue();
            assertThat(state.getPendingPromotions())
                    .as("#407: el set de pendientes drena tras la promoción")
                    .isEmpty();
            assertThat(state.getPlayers().get(Player.TWO).getActivePokemon())
                    .as("#407: el Pokémon de banca quedó como nuevo Activo")
                    .isSameAs(p2Bench);
            assertThat(state.getPlayers().get(Player.TWO).getBench())
                    .as("#407: la banca ya no contiene al promovido")
                    .doesNotContain(p2Bench);
            assertThat(state.getCurrentPlayer())
                    .as("#407: el turno pasa al rival tras la promoción")
                    .isEqualTo(Player.TWO);
            assertThat(state.getCurrentPhase())
                    .as("#407: el rival arranca en MAIN tras DRAW automático")
                    .isEqualTo(TurnPhase.MAIN);
        }

        @Test
        @DisplayName("#407/#409 — durante las pausas ninguna acción del turn-holder se acepta excepto la esperada")
        void play_should_rejectAnyAction_when_awaitingReplacement() {
            CardInPlay p1Active = fireActive();
            CardInPlay p2Active = waterActive();
            CardInPlay p2Bench = waterBench();
            GameState state = buildStateAtMain(p1Active, p2Active, p2Bench, 2);
            engine.play(state, new AttackAction(Player.ONE, fireAttack())); // → AWAIT_PRIZE_SELECTION
            assertThat(state.getCurrentPhase()).isEqualTo(TurnPhase.AWAIT_PRIZE_SELECTION);

            assertThat(engine.play(state, new AttackAction(Player.ONE, fireAttack())).valid())
                    .as("#409: re-atacar durante AWAIT_PRIZE_SELECTION debe ser rechazado")
                    .isFalse();
            assertThat(engine.play(state, new EndTurnAction(Player.ONE)).valid())
                    .as("#409: EndTurnAction durante AWAIT_PRIZE_SELECTION debe ser rechazado")
                    .isFalse();

            engine.play(state, new TakePrizeAction(Player.ONE, 0));
            assertThat(state.getCurrentPhase()).isEqualTo(TurnPhase.AWAIT_REPLACEMENT);
            assertThat(engine.play(state, new AttackAction(Player.ONE, fireAttack())).valid())
                    .as("#407: re-atacar durante AWAIT_REPLACEMENT debe ser rechazado")
                    .isFalse();
            assertThat(engine.play(state, new EndTurnAction(Player.ONE)).valid())
                    .as("#407: EndTurnAction durante AWAIT_REPLACEMENT debe ser rechazado")
                    .isFalse();
        }

        @Test
        @DisplayName("#407 — PromoteAction de un jugador que NO está en pendingPromotions se rechaza")
        void play_should_rejectPromote_when_actorIsNotInPendingPromotions() {
            CardInPlay p1Active = fireActive();
            CardInPlay p2Active = waterActive();
            CardInPlay p2Bench = waterBench();
            GameState state = buildStateAtMain(p1Active, p2Active, p2Bench, 2);
            engine.play(state, new AttackAction(Player.ONE, fireAttack())); // pending={TWO}

            ValidationResult result = engine.play(state, new PromoteAction(Player.ONE, 0));

            assertThat(result.valid())
                    .as("#407: PROMOTE del jugador equivocado debe ser rechazado")
                    .isFalse();
        }

        @Test
        @DisplayName("#407 — PromoteAction fuera de AWAIT_REPLACEMENT se rechaza por fase")
        void play_should_rejectPromote_when_phaseIsNotAwaitReplacement() {
            CardInPlay p1Active = fireActive();
            CardInPlay p2Active = sturdyDefender();
            GameState state = buildStateAtMain(p1Active, p2Active, waterBench(), 2);

            // No hay KO, no entra en AWAIT_REPLACEMENT — el promote no aplica.
            ValidationResult result = engine.play(state, new PromoteAction(Player.TWO, 0));

            assertThat(result.valid())
                    .as("#407: PROMOTE sin AWAIT_REPLACEMENT activo debe ser rechazado")
                    .isFalse();
        }

        @Test
        @DisplayName("#407 — PromoteAction con benchIndex inválido se rechaza")
        void play_should_rejectPromote_when_benchIndexIsInvalid() {
            CardInPlay p1Active = fireActive();
            CardInPlay p2Active = waterActive();
            CardInPlay p2Bench = waterBench();
            GameState state = buildStateAtMain(p1Active, p2Active, p2Bench, 2);
            engine.play(state, new AttackAction(Player.ONE, fireAttack())); // → AWAIT

            ValidationResult outOfRange = engine.play(state, new PromoteAction(Player.TWO, 99));
            assertThat(outOfRange.valid())
                    .as("benchIndex fuera de rango → rechazo")
                    .isFalse();

            ValidationResult negative = engine.play(state, new PromoteAction(Player.TWO, -1));
            assertThat(negative.valid())
                    .as("benchIndex negativo → rechazo")
                    .isFalse();
        }

        @Test
        @DisplayName("#449 — sin banca: el ataque KO termina el match (Opción A: victoria > premio)")
        void play_should_finishMatch_when_attackKOsAndDefenderHasNoBench() {
            CardInPlay p1Active = fireActive();
            CardInPlay p2Active = waterActive();
            GameState state = buildStateAtMain(p1Active, p2Active, null, 2);

            ValidationResult attackResult = engine.play(state, new AttackAction(Player.ONE, fireAttack()));

            assertThat(attackResult.valid()).isTrue();
            assertThat(state.getMatchState())
                    .as("RF-01f / Opción A: OPPONENT_NO_POKEMON marca la partida FINISHED inmediatamente")
                    .isEqualTo(MatchState.FINISHED);
            assertThat(state.getPendingPromotions())
                    .as("#449: sin banca no hay nada que promover")
                    .isEmpty();
            assertThat(state.getPendingPrizeSelections())
                    .as("#449: Opción A — la victoria gana sobre la elección de premio")
                    .isZero();
            assertThat(state.getCurrentPhase())
                    .as("#449: no se entra en AWAIT_PRIZE_SELECTION ni AWAIT_REPLACEMENT sobre un match terminado")
                    .isNotIn(TurnPhase.AWAIT_PRIZE_SELECTION, TurnPhase.AWAIT_REPLACEMENT);
        }

        @Test
        @DisplayName("#452 — el engine emite MATCH_FINISHED con winner=ONE y reason=OPPONENT_NO_POKEMON")
        void play_should_emitMatchFinishedEvent_when_attackEndsMatchByKnockout() {
            CardInPlay p1Active = fireActive();
            CardInPlay p2Active = waterActive();
            GameState state = buildStateAtMain(p1Active, p2Active, null, 2);
            CapturingListener listener = new CapturingListener();
            engine.register(listener);

            engine.play(state, new AttackAction(Player.ONE, fireAttack()));

            List<MatchFinishedEvent> finished = listener.eventsOf(MatchFinishedEvent.class);
            assertThat(finished)
                    .as("#452: el engine debe emitir exactamente UN MATCH_FINISHED por transición")
                    .hasSize(1);
            assertThat(finished.get(0).winner()).isEqualTo(Player.ONE);
            assertThat(finished.get(0).reason()).isEqualTo(VictoryReason.OPPONENT_NO_POKEMON);
        }

        @Test
        @DisplayName("#452 — TakePrize del último premio emite MATCH_FINISHED con reason=PRIZES_DEPLETED")
        void play_should_emitMatchFinishedEvent_when_takingLastPrizeEndsMatch() {
            CardInPlay p1Active = fireActive();
            CardInPlay p2Active = waterActive();
            CardInPlay p2Bench = waterBench();
            PlayerState p1State = PlayerState.builder()
                    .activePokemon(p1Active)
                    .bench(new ArrayList<>())
                    .prizeCards(prizesOf(1, "p1"))
                    .hand(new ArrayList<>())
                    .discardPile(new ArrayList<>())
                    .deckPile(new ArrayDeque<>(List.of(prizeCard("deck-p1-0"))))
                    .build();
            PlayerState p2State = PlayerState.builder()
                    .activePokemon(p2Active)
                    .bench(new ArrayList<>(List.of(p2Bench)))
                    .prizeCards(prizesOf(INITIAL_PRIZES, "p2"))
                    .hand(new ArrayList<>())
                    .discardPile(new ArrayList<>())
                    .deckPile(new ArrayDeque<>(List.of(prizeCard("deck-p2-0"))))
                    .build();
            Map<Player, PlayerState> players = new EnumMap<>(Player.class);
            players.put(Player.ONE, p1State);
            players.put(Player.TWO, p2State);
            GameState state = GameState.builder()
                    .matchState(MatchState.ACTIVE)
                    .currentPlayer(Player.ONE)
                    .startingPlayer(Player.ONE)
                    .turnNumber(2)
                    .currentPhase(TurnPhase.MAIN)
                    .players(players)
                    .build();
            CapturingListener listener = new CapturingListener();
            engine.register(listener);

            engine.play(state, new AttackAction(Player.ONE, fireAttack()));
            engine.play(state, new TakePrizeAction(Player.ONE, 0));

            List<MatchFinishedEvent> finished = listener.eventsOf(MatchFinishedEvent.class);
            assertThat(finished).hasSize(1);
            assertThat(finished.get(0).winner()).isEqualTo(Player.ONE);
            assertThat(finished.get(0).reason()).isEqualTo(VictoryReason.PRIZES_DEPLETED);
        }

        @Test
        @DisplayName("#449 — TakePrize del último premio termina el match aunque haya AWAIT_REPLACEMENT pendiente")
        void play_should_finishMatch_when_takingLastPrize_evenWithPendingReplacement() {
            CardInPlay p1Active = fireActive();
            CardInPlay p2Active = waterActive();
            CardInPlay p2Bench = waterBench();

            PlayerState p1State = PlayerState.builder()
                    .activePokemon(p1Active)
                    .bench(new ArrayList<>())
                    .prizeCards(prizesOf(1, "p1"))
                    .hand(new ArrayList<>())
                    .discardPile(new ArrayList<>())
                    .deckPile(new ArrayDeque<>(List.of(prizeCard("deck-p1-0"))))
                    .build();
            PlayerState p2State = PlayerState.builder()
                    .activePokemon(p2Active)
                    .bench(new ArrayList<>(List.of(p2Bench)))
                    .prizeCards(prizesOf(INITIAL_PRIZES, "p2"))
                    .hand(new ArrayList<>())
                    .discardPile(new ArrayList<>())
                    .deckPile(new ArrayDeque<>(List.of(prizeCard("deck-p2-0"))))
                    .build();
            Map<Player, PlayerState> players = new EnumMap<>(Player.class);
            players.put(Player.ONE, p1State);
            players.put(Player.TWO, p2State);
            GameState state = GameState.builder()
                    .matchState(MatchState.ACTIVE)
                    .currentPlayer(Player.ONE)
                    .startingPlayer(Player.ONE)
                    .turnNumber(2)
                    .currentPhase(TurnPhase.MAIN)
                    .players(players)
                    .build();

            // Ataque letal: KO al activo de P2. P2 tiene banca → pendingPromotions =
            // {TWO}; P1 tiene 1 premio → pendingPrizeSelections = 1; fase = AWAIT_PRIZE_SELECTION.
            engine.play(state, new AttackAction(Player.ONE, fireAttack()));
            assertThat(state.getCurrentPhase()).isEqualTo(TurnPhase.AWAIT_PRIZE_SELECTION);
            assertThat(state.getPendingPromotions()).containsExactly(Player.TWO);

            // P1 toma su último premio → debe ganar por PRIZES_DEPLETED inmediatamente,
            // sin caer en AWAIT_REPLACEMENT esperando que P2 promueva.
            engine.play(state, new TakePrizeAction(Player.ONE, 0));

            assertThat(state.getMatchState())
                    .as("#449: tomar el último premio termina el match antes de drenar AWAIT_REPLACEMENT")
                    .isEqualTo(MatchState.FINISHED);
            assertThat(state.getCurrentPhase())
                    .as("#449: no se entra en AWAIT_REPLACEMENT sobre un match terminado")
                    .isNotEqualTo(TurnPhase.AWAIT_REPLACEMENT);
        }

        // ---- helpers ----

        private static CardInPlay sturdyDefender() {
            Card card = Card.builder()
                    .id("sturdy-407-001")
                    .name("Sturdy Defender")
                    .type(CardType.POKEMON_BASICO)
                    .elementType(ElementType.PSYCHIC)
                    .hp(100)
                    .weaknessType(ElementType.DARKNESS)
                    .resistanceType(null)
                    .retreatCost(1)
                    .attacks(List.of())
                    .build();
            return CardInPlay.builder()
                    .card(card)
                    .attachedEnergies(new ArrayList<>())
                    .conditions(new ArrayList<>())
                    .build();
        }

        private GameState buildStateAtMain(
                CardInPlay p1Active,
                CardInPlay p2Active,
                CardInPlay p2BenchCard,
                int turnNumber) {

            List<CardInPlay> p2BenchList = new ArrayList<>();
            if (p2BenchCard != null) {
                p2BenchList.add(p2BenchCard);
            }

            PlayerState p1State = PlayerState.builder()
                    .activePokemon(p1Active)
                    .bench(new ArrayList<>())
                    .prizeCards(prizesOf(INITIAL_PRIZES, "p1"))
                    .hand(new ArrayList<>())
                    .discardPile(new ArrayList<>())
                    .deckPile(new ArrayDeque<>(List.of(prizeCard("deck-p1-0"))))
                    .build();

            PlayerState p2State = PlayerState.builder()
                    .activePokemon(p2Active)
                    .bench(p2BenchList)
                    .prizeCards(prizesOf(INITIAL_PRIZES, "p2"))
                    .hand(new ArrayList<>())
                    .discardPile(new ArrayList<>())
                    .deckPile(new ArrayDeque<>(List.of(prizeCard("deck-p2-0"))))
                    .build();

            Map<Player, PlayerState> players = new EnumMap<>(Player.class);
            players.put(Player.ONE, p1State);
            players.put(Player.TWO, p2State);

            return GameState.builder()
                    .matchState(MatchState.ACTIVE)
                    .currentPlayer(Player.ONE)
                    .startingPlayer(Player.ONE)
                    .turnNumber(turnNumber)
                    .currentPhase(TurnPhase.MAIN)
                    .players(players)
                    .build();
        }
    }

    // ====================================================================
    // Funcionalidades fuera de alcance — issue #66
    // ====================================================================

    /**
     * EVOLUCIÓN: {@code EvolveAction} no está soportada por el motor actualmente.
     * {@link DefaultGameEngine#play} la rechaza con "not yet supported".
     * Este test documenta la limitación — no la ignora.
     *
     * <p>Cuando el motor implemente {@code EvolveAction} (issue pendiente),
     * este test debe convertirse en un test de integración real de evolución.</p>
     */
    @Test
    @Disabled("(Deseable #66) — EvolveAction no soportada por DefaultGameEngine (necesita wiring de EvolveAction) — fuera de alcance")
    @DisplayName("(Deseable #66) — Evolución de un Pokémon Básico a Etapa 1")
    void evolve_should_applyEvolutionRules_when_evolveActionIsSupported() {
        // Este test es un placeholder. EvolveAction.execute() actualmente devuelve
        // ValidationResult.invalid("Action EVOLVE is not yet supported by the engine").
        // Ver DefaultGameEngine.unsupported() — el switch exhaustivo rechaza EvolveAction.

        CardInPlay p1Active = fireActive();
        CardInPlay p2Active = waterActive();
        GameState state = buildStateForTurn2Attack(p1Active, p2Active, waterBench());
        state.setCurrentPhase(TurnPhase.MAIN);
        state.setTurnNumber(2);

        Card evolutionCard = Card.builder()
                .id("test-evolution")
                .name("Charmeleon")
                .type(CardType.POKEMON_FASE_1)
                .evolvesFrom("Charmander")
                .hp(90)
                .elementType(ElementType.FIRE)
                .build();

        ValidationResult result = engine.play(state,
                new EvolveAction(Player.ONE, evolutionCard,
                        ar.edu.utn.frc.tup.piii.engine.action.BoardPosition.active()));

        assertThat(result.valid()).isFalse();
        assertThat(result.errorMessage()).contains("not yet supported");
    }

    // ====================================================================
    // Helpers de construcción de cartas y estados
    // ====================================================================

    /** Crea el Activo de P1: Pokémon Fuego con energía adjunta para poder usar el ataque. */
    private static CardInPlay fireActive() {
        Card fireCard = Card.builder()
                .id("fire-001")
                .name("Charizard")
                .type(CardType.POKEMON_BASICO)
                .elementType(ElementType.FIRE)
                .hp(FIRE_HP)
                .weaknessType(ElementType.WATER)
                .resistanceType(null)
                .retreatCost(2)
                .attacks(List.of())
                .build();

        Card fireEnergy = Card.builder()
                .id("fe-001")
                .name("Fire Energy")
                .type(CardType.ENERGIA_BASICA)
                .elementType(ElementType.FIRE)
                .build();

        return CardInPlay.builder()
                .card(fireCard)
                .attachedEnergies(new ArrayList<>(List.of(fireEnergy)))
                .conditions(new ArrayList<>())
                .build();
    }

    /**
     * Crea un Pokémon Agua para el Activo de P2.
     * Débil a Fuego (weaknessType=FIRE): 40 base × 2 = 80 ≥ 60 HP → KO.
     */
    private static CardInPlay waterActive() {
        return buildWaterPokemon("water-001", WATER_HP);
    }

    /** Crea un Pokémon Agua para la Banca de P2. */
    private static CardInPlay waterBench() {
        return buildWaterPokemon("water-bench-001", WATER_BENCH_HP);
    }

    /** Construye un Pokémon Agua con el id e HP dados. */
    private static CardInPlay buildWaterPokemon(String id, int hp) {
        Card waterCard = Card.builder()
                .id(id)
                .name("Squirtle-" + id)
                .type(CardType.POKEMON_BASICO)
                .elementType(ElementType.WATER)
                .hp(hp)
                .weaknessType(ElementType.FIRE)
                .resistanceType(null)
                .retreatCost(1)
                .attacks(List.of())
                .build();
        return CardInPlay.builder()
                .card(waterCard)
                .attachedEnergies(new ArrayList<>())
                .conditions(new ArrayList<>())
                .build();
    }

    /** Pokémon Fuego del Activo de P1 con condición ENVENENADO ya aplicada. */
    private static CardInPlay buildPoisonedFirePokemon() {
        CardInPlay pokemon = fireActive();
        pokemon.getConditions().add(StatusCondition.ENVENENADO);
        return pokemon;
    }

    /** Ataque Fuego que requiere 1 Energía Fuego (cubierta por la energía adjunta). */
    private static Attack fireAttack() {
        return Attack.builder()
                .name("Fire Spin")
                .baseDamage(BASE_DAMAGE_FIRE)
                .energyCost(List.of(ElementType.FIRE))
                .build();
    }

    /** Carta de premio genérica (solo necesita tener un id). */
    private static Card prizeCard(String id) {
        return Card.builder().id(id).name("Prize-" + id).build();
    }

    /** Lista de N cartas de premio con prefijo dado. */
    private static List<Card> prizesOf(int count, String prefix) {
        List<Card> prizes = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            prizes.add(prizeCard(prefix + "-prize-" + i));
        }
        return prizes;
    }

    /** Lista de Banca con un único Pokémon. */
    private static List<CardInPlay> benchWith(CardInPlay pokemon) {
        return new ArrayList<>(List.of(pokemon));
    }

    /**
     * Construye un {@link GameState} listo para que P1 ataque en turno 2
     * (ya pasó el primer turno del jugador inicial, así RF-01b no bloquea).
     */
    private static GameState buildStateForTurn2Attack(
            CardInPlay p1Active, CardInPlay p2Active, CardInPlay p2BenchCard) {

        List<CardInPlay> p2BenchList = new ArrayList<>();
        if (p2BenchCard != null) {
            p2BenchList.add(p2BenchCard);
        }

        PlayerState p1State = PlayerState.builder()
                .activePokemon(p1Active)
                .bench(new ArrayList<>())
                .prizeCards(prizesOf(INITIAL_PRIZES, "p1"))
                .hand(new ArrayList<>())
                .discardPile(new ArrayList<>())
                .deckPile(new ArrayDeque<>())
                .build();

        PlayerState p2State = PlayerState.builder()
                .activePokemon(p2Active)
                .bench(p2BenchList)
                .prizeCards(prizesOf(INITIAL_PRIZES, "p2"))
                .hand(new ArrayList<>())
                .discardPile(new ArrayList<>())
                .deckPile(new ArrayDeque<>())
                .build();

        Map<Player, PlayerState> players = new EnumMap<>(Player.class);
        players.put(Player.ONE, p1State);
        players.put(Player.TWO, p2State);

        // Turno 2, fase ATTACK — P1 puede atacar (RF-01b no bloquea)
        return GameState.builder()
                .matchState(MatchState.ACTIVE)
                .currentPlayer(Player.ONE)
                .startingPlayer(Player.ONE)
                .turnNumber(2)
                .currentPhase(TurnPhase.ATTACK)
                .players(players)
                .build();
    }

    /**
     * Construye un {@link GameState} en el que {@code current} es el jugador EN TURNO
     * (con {@code startingPlayer} fijo en {@link Player#ONE}), listo para invocar
     * {@link TurnManager#startTurn} con un mazo de {@code deckCards} cartas y verificar
     * el robo. Si se invoca con {@code current = }{@link Player#TWO}, entonces
     * {@code current != startingPlayer} y el robo del turno 1 ya no se omite.
     */
    private static GameState buildDrawPhaseState(Player current, int turnNumber, int deckCards) {
        Deque<Card> deck = new ArrayDeque<>();
        for (int i = 0; i < deckCards; i++) {
            deck.add(prizeCard("deck-" + current + "-" + i));
        }

        PlayerState currentState = PlayerState.builder()
                .activePokemon(fireActive())
                .bench(new ArrayList<>())
                .prizeCards(prizesOf(INITIAL_PRIZES, "cur"))
                .hand(new ArrayList<>())
                .discardPile(new ArrayList<>())
                .deckPile(deck)
                .build();

        PlayerState otherState = PlayerState.builder()
                .activePokemon(waterActive())
                .bench(benchWith(waterBench()))
                .prizeCards(prizesOf(INITIAL_PRIZES, "opp"))
                .hand(new ArrayList<>())
                .discardPile(new ArrayList<>())
                .deckPile(new ArrayDeque<>())
                .build();

        Map<Player, PlayerState> players = new EnumMap<>(Player.class);
        players.put(current, currentState);
        players.put(current.opponent(), otherState);

        // startTurn fija la fase a DRAW por sí mismo; la fase inicial es indistinta.
        return GameState.builder()
                .matchState(MatchState.ACTIVE)
                .currentPlayer(current)
                .startingPlayer(Player.ONE)
                .turnNumber(turnNumber)
                .currentPhase(TurnPhase.MAIN)
                .players(players)
                .build();
    }

    /** Capturing listener used by #452 tests to assert engine event emission. */
    private static final class CapturingListener implements MatchEventListener {
        private final List<MatchEvent> events = new ArrayList<>();

        @Override
        public void onMatchEvent(MatchEvent event) {
            events.add(event);
        }

        <T extends MatchEvent> List<T> eventsOf(Class<T> type) {
            return events.stream().filter(type::isInstance).map(type::cast).toList();
        }
    }
}
