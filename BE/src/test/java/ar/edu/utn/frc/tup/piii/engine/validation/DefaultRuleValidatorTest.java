package ar.edu.utn.frc.tup.piii.engine.validation;

import static org.assertj.core.api.Assertions.assertThat;

import ar.edu.utn.frc.tup.piii.engine.action.AttachEnergyAction;
import ar.edu.utn.frc.tup.piii.engine.action.AttackAction;
import ar.edu.utn.frc.tup.piii.engine.action.BoardPosition;
import ar.edu.utn.frc.tup.piii.engine.action.EndTurnAction;
import ar.edu.utn.frc.tup.piii.engine.action.EvolveAction;
import ar.edu.utn.frc.tup.piii.engine.action.PlaceBasicAction;
import ar.edu.utn.frc.tup.piii.engine.action.PlayTrainerAction;
import ar.edu.utn.frc.tup.piii.engine.action.PlayerAction;
import ar.edu.utn.frc.tup.piii.engine.action.PromoteAction;
import ar.edu.utn.frc.tup.piii.engine.action.RetreatAction;
import ar.edu.utn.frc.tup.piii.engine.action.TakePrizeAction;
import ar.edu.utn.frc.tup.piii.engine.action.TargetRef;
import ar.edu.utn.frc.tup.piii.engine.action.UseAbilityAction;
import ar.edu.utn.frc.tup.piii.engine.action.ValidationResult;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Ability;
import ar.edu.utn.frc.tup.piii.engine.model.card.AbilityType;
import ar.edu.utn.frc.tup.piii.engine.model.card.Attack;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.CardType;
import ar.edu.utn.frc.tup.piii.engine.model.card.ElementType;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.MatchState;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import ar.edu.utn.frc.tup.piii.engine.model.state.StadiumInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.state.TurnPhase;
import ar.edu.utn.frc.tup.piii.engine.effect.ability.passive.PassiveAbilityRegistry;
import ar.edu.utn.frc.tup.piii.engine.model.status.StatusCondition;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * Covers both layers of {@link DefaultRuleValidator} (RF-01 / RF-03):
 * <ul>
 *   <li>turn / phase / ownership — the rules that depend only on whose turn it
 *       is and which phase is active;</li>
 *   <li>resource / board — bench space, evolution timing, energy/trainer
 *       per-turn limits, retreat cost and the special-condition block on
 *       attack.</li>
 * </ul>
 *
 * <p>Each test starts from a "legal" baseline (current player acting in the
 * right phase with a non-empty board) and breaks exactly one thing, so the
 * asserted outcome is unambiguous and a single rule is exercised at a time.</p>
 */
class DefaultRuleValidatorTest {

    private RuleValidator validator;

    @BeforeEach
    void setUp() {
        validator = new DefaultRuleValidator(new PassiveAbilityRegistry(Map.of()));
    }

    // ====================================================================
    // Layer 1 — turn / phase / ownership
    // ====================================================================

    @Nested
    @DisplayName("turno / fase / pertenencia")
    class TurnPhaseOwnership {

        @Test
        @DisplayName("RF-03 — acción del jugador que no está en turno → inválida")
        void actorIsNotCurrentPlayer_isInvalid() {
            GameState state = game(TurnPhase.MAIN, Player.ONE, Player.ONE, 3);

            ValidationResult result = validator.validate(state, new EndTurnAction(Player.TWO));

            assertThat(result.valid()).isFalse();
            assertThat(result.errorMessage()).isNotBlank();
        }

        @Test
        @DisplayName("RF-01b — acción de MAIN intentada en fase ATTACK → inválida")
        void mainActionOutsideMainPhase_isInvalid() {
            GameState state = game(TurnPhase.ATTACK, Player.ONE, Player.ONE, 3);

            ValidationResult result = validator.validate(state,
                    new PlaceBasicAction(Player.ONE, basicPokemon("pikachu"), 0));

            assertThat(result.valid()).isFalse();
            assertThat(result.errorMessage()).isNotBlank();
        }

        @Test
        @DisplayName("#391 — atacar en MAIN ya es válido: el engine auto-avanza a ATTACK")
        void attackInMainPhase_isValid() {
            // Turno 3, jugador en turno con activo sano. Tras #391, MAIN ya no rechaza:
            // declarar un ataque desde MAIN es la entrada player-driven a la fase ATTACK.
            GameState state = gameWithActive(TurnPhase.MAIN, Player.ONE, Player.ONE, 3,
                    healthyActive());

            ValidationResult result = validator.validate(state, new AttackAction(Player.ONE, sampleAttack()));

            assertThat(result.valid()).isTrue();
            assertThat(result.errorMessage()).isNull();
        }

        @Test
        @DisplayName("#391 — atacar fuera de MAIN/ATTACK (e.g. BETWEEN_TURNS) sigue siendo inválido")
        void attackOutsideMainOrAttackPhase_isInvalid() {
            GameState state = gameWithActive(TurnPhase.BETWEEN_TURNS, Player.ONE, Player.ONE, 3,
                    healthyActive());

            ValidationResult result = validator.validate(state, new AttackAction(Player.ONE, sampleAttack()));

            assertThat(result.valid()).isFalse();
            assertThat(result.errorMessage()).isNotBlank();
        }

        @Test
        @DisplayName("RF-01b — atacar en fase ATTACK en un turno posterior al primero → válida")
        void attackInAttackPhaseAfterFirstTurn_isValid() {
            // Turno 2: juega el jugador que NO empezó, ya puede atacar.
            GameState state = gameWithActive(TurnPhase.ATTACK, Player.TWO, Player.ONE, 2,
                    healthyActive());

            ValidationResult result = validator.validate(state, new AttackAction(Player.TWO, sampleAttack()));

            assertThat(result.valid()).isTrue();
            assertThat(result.errorMessage()).isNull();
        }

        @Test
        @DisplayName("RF-01b — el jugador que empieza NO puede atacar en su primer turno → inválida")
        void startingPlayerAttackingOnFirstTurn_isInvalid() {
            GameState state = gameWithActive(TurnPhase.ATTACK, Player.ONE, Player.ONE, 1,
                    healthyActive());

            ValidationResult result = validator.validate(state, new AttackAction(Player.ONE, sampleAttack()));

            assertThat(result.valid()).isFalse();
            assertThat(result.errorMessage()).isNotBlank();
        }

        @Test
        @DisplayName("END_TURN no está atado a fase MAIN — pasa la capa de fase")
        void endTurnIsNotPhaseRestricted() {
            GameState state = game(TurnPhase.ATTACK, Player.ONE, Player.ONE, 3);

            ValidationResult result = validator.validate(state, new EndTurnAction(Player.ONE));

            assertThat(result.valid()).isTrue();
        }
    }

    // ====================================================================
    // Layer 2 — resource / board
    // ====================================================================

    @Nested
    @DisplayName("colocar Pokémon Básico en Banca (RF-01b)")
    class PlaceBasic {

        @Test
        @DisplayName("Banca con espacio + carta Básica → válida")
        void benchHasSpaceAndCardIsBasic_isValid() {
            GameState state = gameWithBench(TurnPhase.MAIN, Player.ONE, Player.ONE, 3, 2);

            ValidationResult result = validator.validate(state,
                    new PlaceBasicAction(Player.ONE, basicPokemon("squirtle"), 2));

            assertThat(result.valid()).isTrue();
        }

        @Test
        @DisplayName("Banca con espacio + Pok\u00e9mon-EX \u2192 v\u00e1lida porque cuenta como B\u00e1sico")
        void benchHasSpaceAndCardIsPokemonEx_isValid() {
            GameState state = gameWithBench(TurnPhase.MAIN, Player.ONE, Player.ONE, 3, 2);

            ValidationResult result = validator.validate(state,
                    new PlaceBasicAction(Player.ONE, card("venusaur-ex", CardType.POKEMON_EX), 2));

            assertThat(result.valid()).isTrue();
        }

        @Test
        @DisplayName("Banca llena (5 Pokémon) → inválida con mensaje accionable")
        void benchIsFull_isInvalid() {
            GameState state = gameWithBench(TurnPhase.MAIN, Player.ONE, Player.ONE, 3, 5);

            ValidationResult result = validator.validate(state,
                    new PlaceBasicAction(Player.ONE, basicPokemon("squirtle"), 0));

            assertThat(result.valid()).isFalse();
            assertThat(result.errorMessage()).contains("Banca");
        }

        @Test
        @DisplayName("Carta no Básica (Fase 1) → inválida")
        void cardIsNotBasic_isInvalid() {
            GameState state = gameWithBench(TurnPhase.MAIN, Player.ONE, Player.ONE, 3, 0);
            Card phase1 = card("ivysaur", CardType.POKEMON_FASE_1);

            ValidationResult result = validator.validate(state, new PlaceBasicAction(Player.ONE, phase1, 0));

            assertThat(result.valid()).isFalse();
            assertThat(result.errorMessage()).contains("Básicos");
        }

        @Test
        @DisplayName("Carta MEGA_EX no puede colocarse como Básico → inválida")
        void megaExCardIsRejectedAsBasic_isInvalid() {
            GameState state = gameWithBench(TurnPhase.MAIN, Player.ONE, Player.ONE, 3, 0);
            Card megaEx = card("m-charizard-ex", CardType.MEGA_EX);

            ValidationResult result = validator.validate(state, new PlaceBasicAction(Player.ONE, megaEx, 0));

            assertThat(result.valid()).isFalse();
            assertThat(result.errorMessage()).contains("Básicos");
        }
    }

    @Nested
    @DisplayName("evolucionar (RF-01b)")
    class Evolve {

        @Test
        @DisplayName("Después del primer turno, target en juego desde antes, evolvesFrom coincide → válida")
        void targetSettledAndAfterFirstTurn_isValid() {
            CardInPlay settled = settledActive(); // card name = "pikachu"
            GameState state = gameWithActive(TurnPhase.MAIN, Player.ONE, Player.ONE, 3, settled);

            ValidationResult result = validator.validate(state,
                    new EvolveAction(Player.ONE,
                            evolutionCard("raichu", CardType.POKEMON_FASE_1, "pikachu"),
                            BoardPosition.active()));

            assertThat(result.valid()).isTrue();
        }

        @Test
        @DisplayName("evolvesFrom no coincide con el nombre del Pokémon en el slot → inválida")
        void evolvesFromDoesNotMatchTargetName_isInvalid() {
            CardInPlay settled = settledActive(); // card name = "pikachu"
            GameState state = gameWithActive(TurnPhase.MAIN, Player.ONE, Player.ONE, 3, settled);

            ValidationResult result = validator.validate(state,
                    new EvolveAction(Player.ONE,
                            evolutionCard("ivysaur", CardType.POKEMON_FASE_1, "bulbasaur"),
                            BoardPosition.active()));

            assertThat(result.valid()).isFalse();
            assertThat(result.errorMessage()).contains("no puede evolucionar");
        }

        @Test
        @DisplayName("evolvesFrom null en la carta de evolución → inválida")
        void evolvesFromNullInEvolutionCard_isInvalid() {
            CardInPlay settled = settledActive();
            GameState state = gameWithActive(TurnPhase.MAIN, Player.ONE, Player.ONE, 3, settled);

            ValidationResult result = validator.validate(state,
                    new EvolveAction(Player.ONE, card("unknown", CardType.POKEMON_FASE_1),
                            BoardPosition.active()));

            assertThat(result.valid()).isFalse();
            assertThat(result.errorMessage()).contains("no puede evolucionar");
        }

        @Test
        @DisplayName("evolvesFrom case-insensitive coincide con el nombre del target → válida")
        void evolvesFromMatchesCaseInsensitive_isValid() {
            CardInPlay settled = settledActive(); // card name = "pikachu"
            GameState state = gameWithActive(TurnPhase.MAIN, Player.ONE, Player.ONE, 3, settled);

            ValidationResult result = validator.validate(state,
                    new EvolveAction(Player.ONE,
                            evolutionCard("raichu", CardType.POKEMON_FASE_1, "PIKACHU"),
                            BoardPosition.active()));

            assertThat(result.valid()).isTrue();
        }

        @Test
        @DisplayName("Primer turno del jugador que empieza → inválida")
        void startingPlayerOnTurnOne_isInvalid() {
            CardInPlay settled = settledActive();
            GameState state = gameWithActive(TurnPhase.MAIN, Player.ONE, Player.ONE, 1, settled);

            ValidationResult result = validator.validate(state,
                    new EvolveAction(Player.ONE, card("ivysaur", CardType.POKEMON_FASE_1),
                            BoardPosition.active()));

            assertThat(result.valid()).isFalse();
            assertThat(result.errorMessage()).contains("primer turno");
        }

        @Test
        @DisplayName("Primer turno del jugador que no empieza (turno 2) → inválida")
        void nonStartingPlayerOnTurnTwo_isInvalid() {
            CardInPlay settled = settledActive();
            GameState state = gameWithActive(TurnPhase.MAIN, Player.TWO, Player.ONE, 2, settled);

            ValidationResult result = validator.validate(state,
                    new EvolveAction(Player.TWO, card("ivysaur", CardType.POKEMON_FASE_1),
                            BoardPosition.active()));

            assertThat(result.valid()).isFalse();
        }

        @Test
        @DisplayName("Target entró en juego este turno → inválida")
        void targetEnteredPlayThisTurn_isInvalid() {
            CardInPlay justPlaced = healthyActive();
            justPlaced.setEnteredPlayThisTurn(true);
            GameState state = gameWithActive(TurnPhase.MAIN, Player.ONE, Player.ONE, 3, justPlaced);

            ValidationResult result = validator.validate(state,
                    new EvolveAction(Player.ONE, card("ivysaur", CardType.POKEMON_FASE_1),
                            BoardPosition.active()));

            assertThat(result.valid()).isFalse();
            assertThat(result.errorMessage()).contains("este turno");
        }

        @Test
        @DisplayName("Posición sin Pokémon (bench slot vacío) → inválida")
        void targetSlotEmpty_isInvalid() {
            GameState state = gameWithBench(TurnPhase.MAIN, Player.ONE, Player.ONE, 3, 0);

            ValidationResult result = validator.validate(state,
                    new EvolveAction(Player.ONE, card("ivysaur", CardType.POKEMON_FASE_1),
                            BoardPosition.bench(2)));

            assertThat(result.valid()).isFalse();
            assertThat(result.errorMessage()).contains("posición");
        }

        @Test
        @DisplayName("#536 — MEGA_EX evoluciona desde POKEMON_EX cuando evolvesFrom coincide → válida")
        void megaExEvolvesFromPokemonEx_isValid() {
            // #536: once the mapper correctly classifies MEGA_EX cards, evolving
            // a POKEMON_EX (e.g. Charizard-EX) into a MEGA_EX must be valid.
            CardInPlay charizardEx = CardInPlay.builder()
                    .card(Card.builder().id("xy1-12").name("Charizard-EX")
                            .type(CardType.POKEMON_EX).build())
                    .attachedEnergies(new java.util.ArrayList<>())
                    .conditions(new java.util.ArrayList<>())
                    .build();
            charizardEx.setEnteredPlayThisTurn(false);
            GameState state = gameWithActive(TurnPhase.MAIN, Player.ONE, Player.ONE, 3, charizardEx);

            ValidationResult result = validator.validate(state,
                    new EvolveAction(Player.ONE,
                            evolutionCard("xy1-13", CardType.MEGA_EX, "Charizard-EX"),
                            BoardPosition.active()));

            assertThat(result.valid()).isTrue();
        }
    }

    @Nested
    @DisplayName("unir Energía (RF-01b, 1 por turno)")
    class AttachEnergy {

        @Test
        @DisplayName("No unió Energía este turno + target activo → válida")
        void freshTurnWithActiveTarget_isValid() {
            GameState state = gameWithActive(TurnPhase.MAIN, Player.ONE, Player.ONE, 3, healthyActive());

            ValidationResult result = validator.validate(state,
                    new AttachEnergyAction(Player.ONE, energyCard(CardType.ENERGIA_BASICA),
                            BoardPosition.active()));

            assertThat(result.valid()).isTrue();
        }

        @Test
        @DisplayName("Energía especial cuenta para el mismo límite → válida si es la primera")
        void specialEnergyCountsAsFirstEnergy_isValid() {
            GameState state = gameWithActive(TurnPhase.MAIN, Player.ONE, Player.ONE, 3, healthyActive());

            ValidationResult result = validator.validate(state,
                    new AttachEnergyAction(Player.ONE, energyCard(CardType.ENERGIA_ESPECIAL),
                            BoardPosition.active()));

            assertThat(result.valid()).isTrue();
        }

        @Test
        @DisplayName("Ya unió Energía este turno → inválida")
        void energyAlreadyAttachedThisTurn_isInvalid() {
            GameState state = gameWithActive(TurnPhase.MAIN, Player.ONE, Player.ONE, 3, healthyActive());
            playerStateOf(state, Player.ONE).setEnergyAttachedThisTurn(true);

            ValidationResult result = validator.validate(state,
                    new AttachEnergyAction(Player.ONE, energyCard(CardType.ENERGIA_BASICA),
                            BoardPosition.active()));

            assertThat(result.valid()).isFalse();
            assertThat(result.errorMessage()).contains("Energía");
        }

        @Test
        @DisplayName("Carta que no es Energía → inválida")
        void cardIsNotEnergy_isInvalid() {
            GameState state = gameWithActive(TurnPhase.MAIN, Player.ONE, Player.ONE, 3, healthyActive());

            ValidationResult result = validator.validate(state,
                    new AttachEnergyAction(Player.ONE, basicPokemon("pikachu"), BoardPosition.active()));

            assertThat(result.valid()).isFalse();
            assertThat(result.errorMessage()).contains("Energía");
        }

        @Test
        @DisplayName("Target sin Pokémon → inválida")
        void targetSlotEmpty_isInvalid() {
            GameState state = gameWithBench(TurnPhase.MAIN, Player.ONE, Player.ONE, 3, 0);

            ValidationResult result = validator.validate(state,
                    new AttachEnergyAction(Player.ONE, energyCard(CardType.ENERGIA_BASICA),
                            BoardPosition.bench(0)));

            assertThat(result.valid()).isFalse();
        }
    }

    @Nested
    @DisplayName("jugar Entrenador (RF-01b, límites por subtipo)")
    class PlayTrainer {

        @Test
        @DisplayName("Objeto sin límite por turno → válida aun habiendo jugado uno antes")
        void objectIsUnlimited_isValid() {
            GameState state = game(TurnPhase.MAIN, Player.ONE, Player.ONE, 3);

            ValidationResult result = validator.validate(state,
                    new PlayTrainerAction(Player.ONE, card("potion", CardType.ENTRENADOR_OBJETO)));

            assertThat(result.valid()).isTrue();
        }

        @Test
        @DisplayName("Herramienta sobre un Activo con slot libre → válida (sin límite por turno)")
        void herramientaOnActiveWithFreeSlot_isValid() {
            GameState state = gameWithActive(TurnPhase.MAIN, Player.ONE, Player.ONE, 3,
                    healthyActive());

            ValidationResult result = validator.validate(state,
                    new PlayTrainerAction(Player.ONE,
                            card("tool", CardType.ENTRENADOR_HERRAMIENTA)));

            assertThat(result.valid()).isTrue();
        }

        @Test
        @DisplayName("Herramienta sin Pokémon Activo → inválida (#99)")
        void herramientaWithoutActive_isInvalid() {
            GameState state = game(TurnPhase.MAIN, Player.ONE, Player.ONE, 3);

            ValidationResult result = validator.validate(state,
                    new PlayTrainerAction(Player.ONE,
                            card("tool", CardType.ENTRENADOR_HERRAMIENTA)));

            assertThat(result.valid()).isFalse();
            assertThat(result.errorMessage()).contains("Herramienta");
        }

        @Test
        @DisplayName("Herramienta sobre un Activo con Tool ya adjunta → inválida (#99)")
        void herramientaOnActiveWithToolAttached_isInvalid() {
            CardInPlay active = healthyActive();
            active.setAttachedTool(card("existing-tool", CardType.ENTRENADOR_HERRAMIENTA));
            GameState state = gameWithActive(TurnPhase.MAIN, Player.ONE, Player.ONE, 3, active);

            ValidationResult result = validator.validate(state,
                    new PlayTrainerAction(Player.ONE,
                            card("new-tool", CardType.ENTRENADOR_HERRAMIENTA)));

            assertThat(result.valid()).isFalse();
            assertThat(result.errorMessage())
                    .contains("No puedes adjuntar más de una Herramienta por Pokémon");
        }

        @Test
        @DisplayName("Herramienta sobre un Pokémon de Banca con slot libre → válida (#107)")
        void herramientaOnBenchWithFreeSlot_isValid() {
            GameState state = gameWithActiveAndBench(TurnPhase.MAIN, Player.ONE, Player.ONE, 3,
                    healthyActive(), 2);

            ValidationResult result = validator.validate(state,
                    new PlayTrainerAction(Player.ONE,
                            card("tool", CardType.ENTRENADOR_HERRAMIENTA),
                            List.of(TargetRef.bench(Player.ONE, 0))));

            assertThat(result.valid()).isTrue();
        }

        @Test
        @DisplayName("Herramienta sobre un Pokémon de Banca con Tool adjunta → inválida (#107)")
        void herramientaOnBenchWithToolAttached_isInvalid() {
            GameState state = gameWithActiveAndBench(TurnPhase.MAIN, Player.ONE, Player.ONE, 3,
                    healthyActive(), 2);
            playerStateOf(state, Player.ONE).getBench().get(0)
                    .setAttachedTool(card("existing-tool", CardType.ENTRENADOR_HERRAMIENTA));

            ValidationResult result = validator.validate(state,
                    new PlayTrainerAction(Player.ONE,
                            card("new-tool", CardType.ENTRENADOR_HERRAMIENTA),
                            List.of(TargetRef.bench(Player.ONE, 0))));

            assertThat(result.valid()).isFalse();
            assertThat(result.errorMessage())
                    .contains("No puedes adjuntar más de una Herramienta por Pokémon");
        }

        @Test
        @DisplayName("Herramienta sobre una posición de Banca vacía → inválida (#107)")
        void herramientaOnEmptyBenchSlot_isInvalid() {
            GameState state = gameWithActiveAndBench(TurnPhase.MAIN, Player.ONE, Player.ONE, 3,
                    healthyActive(), 0);

            ValidationResult result = validator.validate(state,
                    new PlayTrainerAction(Player.ONE,
                            card("tool", CardType.ENTRENADOR_HERRAMIENTA),
                            List.of(TargetRef.bench(Player.ONE, 0))));

            assertThat(result.valid()).isFalse();
            assertThat(result.errorMessage())
                    .contains("No hay un Pokémon en esa posición");
        }

        @Test
        @DisplayName("Herramienta sobre un Pokémon del rival → inválida (#107)")
        void herramientaOnRivalPokemon_isInvalid() {
            GameState state = gameWithActive(TurnPhase.MAIN, Player.ONE, Player.ONE, 3,
                    healthyActive());
            playerStateOf(state, Player.TWO).setActivePokemon(healthyActive());

            ValidationResult result = validator.validate(state,
                    new PlayTrainerAction(Player.ONE,
                            card("tool", CardType.ENTRENADOR_HERRAMIENTA),
                            List.of(TargetRef.active(Player.TWO))));

            assertThat(result.valid()).isFalse();
            assertThat(result.errorMessage())
                    .contains("Solo puedes adjuntar una Herramienta a tus propios Pokémon");
        }

        @Test
        @DisplayName("Partidario sin haber jugado uno este turno → válida")
        void supporterNotYetPlayed_isValid() {
            GameState state = game(TurnPhase.MAIN, Player.ONE, Player.ONE, 3);

            ValidationResult result = validator.validate(state,
                    new PlayTrainerAction(Player.ONE,
                            card("juniper", CardType.ENTRENADOR_PARTIDARIO)));

            assertThat(result.valid()).isTrue();
        }

        @Test
        @DisplayName("Partidario ya jugado este turno → inválida")
        void supporterAlreadyPlayed_isInvalid() {
            GameState state = game(TurnPhase.MAIN, Player.ONE, Player.ONE, 3);
            playerStateOf(state, Player.ONE).setSupporterPlayedThisTurn(true);

            ValidationResult result = validator.validate(state,
                    new PlayTrainerAction(Player.ONE,
                            card("juniper", CardType.ENTRENADOR_PARTIDARIO)));

            assertThat(result.valid()).isFalse();
            assertThat(result.errorMessage()).contains("Partidario");
        }

        @Test
        @DisplayName("Estadio sin haber jugado uno este turno → válida")
        void stadiumNotYetPlayed_isValid() {
            GameState state = game(TurnPhase.MAIN, Player.ONE, Player.ONE, 3);

            ValidationResult result = validator.validate(state,
                    new PlayTrainerAction(Player.ONE,
                            card("rough-seas", CardType.ENTRENADOR_ESTADIO)));

            assertThat(result.valid()).isTrue();
        }

        @Test
        @DisplayName("Estadio ya jugado este turno → inválida")
        void stadiumAlreadyPlayed_isInvalid() {
            GameState state = game(TurnPhase.MAIN, Player.ONE, Player.ONE, 3);
            playerStateOf(state, Player.ONE).setStadiumPlayedThisTurn(true);

            ValidationResult result = validator.validate(state,
                    new PlayTrainerAction(Player.ONE,
                            card("rough-seas", CardType.ENTRENADOR_ESTADIO)));

            assertThat(result.valid()).isFalse();
            assertThat(result.errorMessage()).contains("Estadio");
        }

        @Test
        @DisplayName("Carta que no es Entrenador → inválida")
        void cardIsNotTrainer_isInvalid() {
            GameState state = game(TurnPhase.MAIN, Player.ONE, Player.ONE, 3);

            ValidationResult result = validator.validate(state,
                    new PlayTrainerAction(Player.ONE, basicPokemon("pikachu")));

            assertThat(result.valid()).isFalse();
        }

        @Test
        @DisplayName("Carta nula → inválida")
        void cardIsNull_isInvalid() {
            GameState state = game(TurnPhase.MAIN, Player.ONE, Player.ONE, 3);

            ValidationResult result = validator.validate(state,
                    new PlayTrainerAction(Player.ONE, null));

            assertThat(result.valid()).isFalse();
        }

        @Nested
        @DisplayName("Evosoda (xy1-116) — validación pre-juego (#538)")
        class Evosoda {

            private static final String EVOSODA_ID = "xy1-116";

            @Test
            @DisplayName("hay evolución compatible en mazo, target asentado → válida")
            void validEvolutionInDeck_isValid() {
                CardInPlay charmander = settled("Charmander");
                GameState state = gameWithActive(TurnPhase.MAIN, Player.ONE, Player.ONE, 3, charmander);
                playerStateOf(state, Player.ONE).setDeckPile(deckWith(evolutionOf("Charmeleon", "Charmander")));

                ValidationResult result = validator.validate(state,
                        new PlayTrainerAction(Player.ONE, evosoda(),
                                List.of(TargetRef.active(Player.ONE))));

                assertThat(result.valid()).isTrue();
            }

            @Test
            @DisplayName("sin evolución compatible en mazo → inválida")
            void noEvolutionInDeck_isInvalid() {
                CardInPlay charmander = settled("Charmander");
                GameState state = gameWithActive(TurnPhase.MAIN, Player.ONE, Player.ONE, 3, charmander);
                playerStateOf(state, Player.ONE).setDeckPile(deckWith(evolutionOf("Ivysaur", "Bulbasaur")));

                ValidationResult result = validator.validate(state,
                        new PlayTrainerAction(Player.ONE, evosoda(),
                                List.of(TargetRef.active(Player.ONE))));

                assertThat(result.valid()).isFalse();
                assertThat(result.errorMessage()).contains("evolución");
            }

            @Test
            @DisplayName("mazo vacío → inválida")
            void emptyDeck_isInvalid() {
                CardInPlay charmander = settled("Charmander");
                GameState state = gameWithActive(TurnPhase.MAIN, Player.ONE, Player.ONE, 3, charmander);
                playerStateOf(state, Player.ONE).setDeckPile(deckWith());

                ValidationResult result = validator.validate(state,
                        new PlayTrainerAction(Player.ONE, evosoda(),
                                List.of(TargetRef.active(Player.ONE))));

                assertThat(result.valid()).isFalse();
                assertThat(result.errorMessage()).contains("evolución");
            }

            @Test
            @DisplayName("target entró en juego este turno → inválida aunque haya evolución en mazo")
            void targetEnteredThisTurn_isInvalid() {
                CardInPlay charmander = settled("Charmander");
                charmander.setEnteredPlayThisTurn(true);
                GameState state = gameWithActive(TurnPhase.MAIN, Player.ONE, Player.ONE, 3, charmander);
                playerStateOf(state, Player.ONE).setDeckPile(deckWith(evolutionOf("Charmeleon", "Charmander")));

                ValidationResult result = validator.validate(state,
                        new PlayTrainerAction(Player.ONE, evosoda(),
                                List.of(TargetRef.active(Player.ONE))));

                assertThat(result.valid()).isFalse();
                assertThat(result.errorMessage()).contains("este turno");
            }

            @Test
            @DisplayName("primer turno del jugador que empieza → inválida")
            void startingPlayerFirstTurn_isInvalid() {
                CardInPlay charmander = settled("Charmander");
                GameState state = gameWithActive(TurnPhase.MAIN, Player.ONE, Player.ONE, 1, charmander);
                playerStateOf(state, Player.ONE).setDeckPile(deckWith(evolutionOf("Charmeleon", "Charmander")));

                ValidationResult result = validator.validate(state,
                        new PlayTrainerAction(Player.ONE, evosoda(),
                                List.of(TargetRef.active(Player.ONE))));

                assertThat(result.valid()).isFalse();
                assertThat(result.errorMessage()).contains("primer turno");
            }

            @Test
            @DisplayName("primer turno del jugador que no empieza (turno 2) → inválida")
            void nonStartingPlayerTurnTwo_isInvalid() {
                CardInPlay charmander = settled("Charmander");
                GameState state = gameWithActive(TurnPhase.MAIN, Player.TWO, Player.ONE, 2, charmander);
                playerStateOf(state, Player.TWO).setDeckPile(deckWith(evolutionOf("Charmeleon", "Charmander")));
                playerStateOf(state, Player.TWO).setActivePokemon(charmander);

                ValidationResult result = validator.validate(state,
                        new PlayTrainerAction(Player.TWO, evosoda(),
                                List.of(TargetRef.active(Player.TWO))));

                assertThat(result.valid()).isFalse();
                assertThat(result.errorMessage()).contains("primer turno");
            }

            @Test
            @DisplayName("sin target explícito → fallback al Activo, valida el mazo")
            void noExplicitTarget_fallsBackToActive_andValidatesDeck() {
                CardInPlay charmander = settled("Charmander");
                GameState state = gameWithActive(TurnPhase.MAIN, Player.ONE, Player.ONE, 3, charmander);
                playerStateOf(state, Player.ONE).setDeckPile(deckWith());

                ValidationResult result = validator.validate(state,
                        new PlayTrainerAction(Player.ONE, evosoda(), List.of()));

                assertThat(result.valid()).isFalse();
                assertThat(result.errorMessage()).contains("evolución");
            }

            // ---- helpers ----

            private static Card evosoda() {
                return Card.builder().id(EVOSODA_ID).name("Evosoda").type(CardType.ENTRENADOR_OBJETO).build();
            }

            private static CardInPlay settled(String name) {
                return CardInPlay.builder()
                        .card(Card.builder().id(name.toLowerCase()).name(name).type(CardType.POKEMON_BASICO).build())
                        .attachedEnergies(new ArrayList<>())
                        .conditions(new ArrayList<>())
                        .build();
            }

            private static Card evolutionOf(String name, String evolvesFrom) {
                return Card.builder().id(name.toLowerCase()).name(name)
                        .type(CardType.POKEMON_FASE_1).evolvesFrom(evolvesFrom).build();
            }

            @SafeVarargs
            private static java.util.Deque<Card> deckWith(Card... cards) {
                return new java.util.ArrayDeque<>(List.of(cards));
            }
        }
    }

    @Nested
    @DisplayName("retirar Activo (RF-01b, 1/turno + costo)")
    class Retreat {

        @Test
        @DisplayName("Activo con Energías suficientes + Banca disponible → válida")
        void enoughEnergyAndReplacement_isValid() {
            CardInPlay active = pokemonInPlayWithEnergies(2, 2);
            GameState state = gameWithActiveAndBench(TurnPhase.MAIN, Player.ONE, Player.ONE, 3,
                    active, 1);

            ValidationResult result = validator.validate(state,
                    new RetreatAction(Player.ONE, BoardPosition.bench(0), List.of()));

            assertThat(result.valid()).isTrue();
        }

        @Test
        @DisplayName("Activo PARALIZADO no puede retirarse")
        void paralyzedActiveCannotRetreat() {
            CardInPlay active = pokemonInPlayWithEnergies(2, 2);
            active.getConditions().add(StatusCondition.PARALIZADO);
            GameState state = gameWithActiveAndBench(TurnPhase.MAIN, Player.ONE, Player.ONE, 3,
                    active, 1);

            ValidationResult result = validator.validate(state,
                    new RetreatAction(Player.ONE, BoardPosition.bench(0), List.of()));

            assertThat(result.valid()).isFalse();
            assertThat(result.errorMessage()).contains("PARALIZADO");
        }

        @Test
        @DisplayName("Activo DORMIDO no puede retirarse")
        void asleepActiveCannotRetreat() {
            CardInPlay active = pokemonInPlayWithEnergies(2, 2);
            active.getConditions().add(StatusCondition.DORMIDO);
            GameState state = gameWithActiveAndBench(TurnPhase.MAIN, Player.ONE, Player.ONE, 3,
                    active, 1);

            ValidationResult result = validator.validate(state,
                    new RetreatAction(Player.ONE, BoardPosition.bench(0), List.of()));

            assertThat(result.valid()).isFalse();
            assertThat(result.errorMessage()).contains("DORMIDO");
        }

        @Test
        @DisplayName("Ya retiró este turno → inválida")
        void alreadyRetreatedThisTurn_isInvalid() {
            CardInPlay active = pokemonInPlayWithEnergies(2, 2);
            GameState state = gameWithActiveAndBench(TurnPhase.MAIN, Player.ONE, Player.ONE, 3,
                    active, 1);
            playerStateOf(state, Player.ONE).setRetreatedThisTurn(true);

            ValidationResult result = validator.validate(state,
                    new RetreatAction(Player.ONE, BoardPosition.bench(0), List.of()));

            assertThat(result.valid()).isFalse();
            assertThat(result.errorMessage()).contains("retiraste");
        }

        @Test
        @DisplayName("Energías unidas insuficientes para pagar el costo → inválida")
        void insufficientEnergiesForCost_isInvalid() {
            CardInPlay active = pokemonInPlayWithEnergies(1, 3); // costo 3, tiene 1
            GameState state = gameWithActiveAndBench(TurnPhase.MAIN, Player.ONE, Player.ONE, 3,
                    active, 1);

            ValidationResult result = validator.validate(state,
                    new RetreatAction(Player.ONE, BoardPosition.bench(0), List.of()));

            assertThat(result.valid()).isFalse();
            assertThat(result.errorMessage()).contains("costo de retiro");
        }

        @Test
        @DisplayName("Costo de retiro 0 (sin Energías necesarias) → válida")
        void zeroCostRetreat_isValid() {
            CardInPlay active = pokemonInPlayWithEnergies(0, 0);
            GameState state = gameWithActiveAndBench(TurnPhase.MAIN, Player.ONE, Player.ONE, 3,
                    active, 1);

            ValidationResult result = validator.validate(state,
                    new RetreatAction(Player.ONE, BoardPosition.bench(0), List.of()));

            assertThat(result.valid()).isTrue();
        }

        @Test
        @DisplayName("Sin Banca para reemplazar al Activo → inválida")
        void noBenchedReplacement_isInvalid() {
            CardInPlay active = pokemonInPlayWithEnergies(2, 2);
            GameState state = gameWithActiveAndBench(TurnPhase.MAIN, Player.ONE, Player.ONE, 3,
                    active, 0);

            ValidationResult result = validator.validate(state,
                    new RetreatAction(Player.ONE, BoardPosition.bench(0), List.of()));

            assertThat(result.valid()).isFalse();
            assertThat(result.errorMessage()).contains("Banca");
        }

        @Test
        @DisplayName("Sin Activo en juego → inválida")
        void noActivePokemon_isInvalid() {
            GameState state = gameWithActiveAndBench(TurnPhase.MAIN, Player.ONE, Player.ONE, 3,
                    null, 1);

            ValidationResult result = validator.validate(state,
                    new RetreatAction(Player.ONE, BoardPosition.bench(0), List.of()));

            assertThat(result.valid()).isFalse();
            assertThat(result.errorMessage()).contains("Activo");
        }

        @Test
        @DisplayName("Costo de retiro null (carta no Pokémon) se trata como 0 → válida")
        void nullRetreatCostBehavesAsZero_isValid() {
            CardInPlay active = pokemonInPlayWithEnergies(0, null);
            GameState state = gameWithActiveAndBench(TurnPhase.MAIN, Player.ONE, Player.ONE, 3,
                    active, 1);

            ValidationResult result = validator.validate(state,
                    new RetreatAction(Player.ONE, BoardPosition.bench(0), List.of()));

            assertThat(result.valid()).isTrue();
        }

        @Test
        @DisplayName("#119 Fairy Garden + Activo de tipo Hada → costo de retiro tratado como 0 (válida sin Energías)")
        void fairyGardenWithFairyActive_makesRetreatFree() {
            CardInPlay active = fairyPokemonInPlay(0, 3);
            GameState state = gameWithActiveAndBench(TurnPhase.MAIN, Player.ONE, Player.ONE, 3,
                    active, 1);
            state.setSharedField(stadium("xy1-117"));

            ValidationResult result = validator.validate(state,
                    new RetreatAction(Player.ONE, BoardPosition.bench(0), List.of()));

            assertThat(result.valid()).isTrue();
        }

        @Test
        @DisplayName("#119 Fairy Garden con Activo NO Hada → el costo de retiro normal sigue vigente")
        void fairyGardenWithNonFairyActive_stillRequiresCost() {
            CardInPlay active = pokemonInPlayWithEnergies(0, 2);
            GameState state = gameWithActiveAndBench(TurnPhase.MAIN, Player.ONE, Player.ONE, 3,
                    active, 1);
            state.setSharedField(stadium("xy1-117"));

            ValidationResult result = validator.validate(state,
                    new RetreatAction(Player.ONE, BoardPosition.bench(0), List.of()));

            assertThat(result.valid()).isFalse();
            assertThat(result.errorMessage()).contains("costo de retiro");
        }

        @Test
        @DisplayName("#119 Estadio distinto de Fairy Garden no exonera al Activo Hada del costo")
        void otherStadiumDoesNotFreeFairyRetreat() {
            CardInPlay active = fairyPokemonInPlay(0, 2);
            GameState state = gameWithActiveAndBench(TurnPhase.MAIN, Player.ONE, Player.ONE, 3,
                    active, 1);
            state.setSharedField(stadium("xy1-126"));

            ValidationResult result = validator.validate(state,
                    new RetreatAction(Player.ONE, BoardPosition.bench(0), List.of()));

            assertThat(result.valid()).isFalse();
            assertThat(result.errorMessage()).contains("costo de retiro");
        }

        @Test
        @DisplayName("DisableRetreatModifier en el activo impide retirar")
        void activeHasDisableRetreatModifier_isInvalid() {
            CardInPlay active = pokemonInPlayWithEnergies(2, 2);
            active.addModifier(new ar.edu.utn.frc.tup.piii.engine.modifier.DisableRetreatModifier(Player.ONE, 1));
            GameState state = gameWithActiveAndBench(TurnPhase.MAIN, Player.ONE, Player.ONE, 3,
                    active, 1);

            ValidationResult result = validator.validate(state,
                    new RetreatAction(Player.ONE, BoardPosition.bench(0), List.of()));

            assertThat(result.valid()).isFalse();
            assertThat(result.errorMessage()).contains("cannot retreat");
        }
    }

    @Nested
    @DisplayName("atacar — capa de target (RF-01e DORMIDO / PARALIZADO)")
    class AttackTarget {

        @Test
        @DisplayName("Activo sin condiciones → válida")
        void activeWithNoConditions_isValid() {
            GameState state = gameWithActive(TurnPhase.ATTACK, Player.ONE, Player.TWO, 2, healthyActive());

            ValidationResult result = validator.validate(state, new AttackAction(Player.ONE, sampleAttack()));

            assertThat(result.valid()).isTrue();
        }

        @Test
        @DisplayName("Activo DORMIDO → inválida")
        void activeAsleep_isInvalid() {
            CardInPlay sleepy = healthyActive();
            sleepy.getConditions().add(StatusCondition.DORMIDO);
            GameState state = gameWithActive(TurnPhase.ATTACK, Player.ONE, Player.TWO, 2, sleepy);

            ValidationResult result = validator.validate(state, new AttackAction(Player.ONE, sampleAttack()));

            assertThat(result.valid()).isFalse();
            assertThat(result.errorMessage()).contains("DORMIDO");
        }

        @Test
        @DisplayName("Activo PARALIZADO → inválida")
        void activeParalyzed_isInvalid() {
            CardInPlay paralyzed = healthyActive();
            paralyzed.getConditions().add(StatusCondition.PARALIZADO);
            GameState state = gameWithActive(TurnPhase.ATTACK, Player.ONE, Player.TWO, 2, paralyzed);

            ValidationResult result = validator.validate(state, new AttackAction(Player.ONE, sampleAttack()));

            assertThat(result.valid()).isFalse();
            assertThat(result.errorMessage()).contains("PARALIZADO");
        }

        @Test
        @DisplayName("Activo ENVENENADO no bloquea el ataque → válida")
        void activePoisonedDoesNotBlockAttack_isValid() {
            CardInPlay poisoned = healthyActive();
            poisoned.getConditions().add(StatusCondition.ENVENENADO);
            GameState state = gameWithActive(TurnPhase.ATTACK, Player.ONE, Player.TWO, 2, poisoned);

            ValidationResult result = validator.validate(state, new AttackAction(Player.ONE, sampleAttack()));

            assertThat(result.valid()).isTrue();
        }

        @Test
        @DisplayName("Sin Pokémon Activo → inválida")
        void noActivePokemon_isInvalid() {
            GameState state = gameWithActive(TurnPhase.ATTACK, Player.ONE, Player.TWO, 2, null);

            ValidationResult result = validator.validate(state, new AttackAction(Player.ONE, sampleAttack()));

            assertThat(result.valid()).isFalse();
            assertThat(result.errorMessage()).contains("Activo");
        }

        @Test
        @DisplayName("DisableAttackModifier en el activo impide atacar")
        void activeHasDisableAttackModifier_isInvalid() {
            CardInPlay active = healthyActive();
            active.addModifier(new ar.edu.utn.frc.tup.piii.engine.modifier.DisableAttackModifier(Player.ONE, 1));
            GameState state = gameWithActive(TurnPhase.ATTACK, Player.ONE, Player.TWO, 2, active);

            ValidationResult result = validator.validate(state, new AttackAction(Player.ONE, sampleAttack()));

            assertThat(result.valid()).isFalse();
            assertThat(result.errorMessage()).contains("cannot attack");
        }

        @Test
        @DisplayName("ReuseLockModifier en el activo impide usar el ataque bloqueado")
        void activeHasReuseLockModifierForChosenAttack_isInvalid() {
            CardInPlay active = healthyActive();
            active.addModifier(new ar.edu.utn.frc.tup.piii.engine.modifier.ReuseLockModifier("scratch", Player.ONE, 1));
            GameState state = gameWithActive(TurnPhase.ATTACK, Player.ONE, Player.TWO, 2, active);

            ValidationResult result = validator.validate(state, new AttackAction(Player.ONE, sampleAttack()));

            assertThat(result.valid()).isFalse();
            assertThat(result.errorMessage()).contains("cannot reuse");
        }

        @Test
        @DisplayName("ReuseLockModifier en el activo permite usar un ataque diferente")
        void activeHasReuseLockModifierForOtherAttack_isValid() {
            CardInPlay active = healthyActive();
            active.addModifier(new ar.edu.utn.frc.tup.piii.engine.modifier.ReuseLockModifier("other_attack", Player.ONE, 1));
            GameState state = gameWithActive(TurnPhase.ATTACK, Player.ONE, Player.TWO, 2, active);

            ValidationResult result = validator.validate(state, new AttackAction(Player.ONE, sampleAttack()));

            assertThat(result.valid()).isTrue();
        }
    }

    @Nested
    @DisplayName("usar Habilidad (#504: activated abilities)")
    class UseAbility {

        @Test
        @DisplayName("USE_ABILITY en fase MAIN con ability ACTIVATED -> valida")
        void useAbilityInMainWithActivatedAbility_isValid() {
            CardInPlay active = inPlayWithAbility("Mystical Fire", AbilityType.ACTIVATED);
            GameState state = gameWithActive(TurnPhase.MAIN, Player.ONE, Player.ONE, 3, active);

            ValidationResult result = validator.validate(state,
                    new UseAbilityAction(Player.ONE, BoardPosition.active(), "Mystical Fire"));

            assertThat(result.valid()).isTrue();
        }

        @Test
        @DisplayName("USE_ABILITY fuera de MAIN -> invalida (capa de fase)")
        void useAbilityOutsideMain_isInvalid() {
            CardInPlay active = inPlayWithAbility("Mystical Fire", AbilityType.ACTIVATED);
            GameState state = gameWithActive(TurnPhase.ATTACK, Player.ONE, Player.ONE, 3, active);

            ValidationResult result = validator.validate(state,
                    new UseAbilityAction(Player.ONE, BoardPosition.active(), "Mystical Fire"));

            assertThat(result.valid()).isFalse();
        }

        @Test
        @DisplayName("source sin Pokemon rechaza USE_ABILITY")
        void sourceWithoutPokemon_isInvalid() {
            GameState state = game(TurnPhase.MAIN, Player.ONE, Player.ONE, 3);

            ValidationResult result = validator.validate(state,
                    new UseAbilityAction(Player.ONE, BoardPosition.active(), "Mystical Fire"));

            assertThat(result.valid()).isFalse();
            assertThat(result.errorMessage()).contains("No Pokemon");
        }

        @Test
        @DisplayName("ability inexistente en la carta rechaza USE_ABILITY")
        void missingAbility_isInvalid() {
            CardInPlay active = inPlayWithAbility("Mystical Fire", AbilityType.ACTIVATED);
            GameState state = gameWithActive(TurnPhase.MAIN, Player.ONE, Player.ONE, 3, active);

            ValidationResult result = validator.validate(state,
                    new UseAbilityAction(Player.ONE, BoardPosition.active(), "Stance Change"));

            assertThat(result.valid()).isFalse();
            assertThat(result.errorMessage()).contains("does not exist");
        }

        @Test
        @DisplayName("ability PASSIVE rechaza USE_ABILITY")
        void passiveAbility_isInvalid() {
            CardInPlay active = inPlayWithAbility("Sweet Veil", AbilityType.PASSIVE);
            GameState state = gameWithActive(TurnPhase.MAIN, Player.ONE, Player.ONE, 3, active);

            ValidationResult result = validator.validate(state,
                    new UseAbilityAction(Player.ONE, BoardPosition.active(), "Sweet Veil"));

            assertThat(result.valid()).isFalse();
            assertThat(result.errorMessage()).contains("activated");
        }

        @Test
        @DisplayName("ability ya usada en el turno rechaza USE_ABILITY")
        void abilityAlreadyUsedThisTurn_isInvalid() {
            CardInPlay active = inPlayWithAbility("Mystical Fire", AbilityType.ACTIVATED);
            active.getAbilitiesUsedThisTurn().add("Mystical Fire");
            GameState state = gameWithActive(TurnPhase.MAIN, Player.ONE, Player.ONE, 3, active);

            ValidationResult result = validator.validate(state,
                    new UseAbilityAction(Player.ONE, BoardPosition.active(), "Mystical Fire"));

            assertThat(result.valid()).isFalse();
            assertThat(result.errorMessage()).contains("already used");
        }

        @Test
        @DisplayName("DisableAbilityModifier en el target impide usar habilidad")
        void targetHasDisableAbilityModifier_isInvalid() {
            CardInPlay active = inPlayWithAbility("Mystical Fire", AbilityType.ACTIVATED);
            active.addModifier(new ar.edu.utn.frc.tup.piii.engine.modifier.DisableAbilityModifier(Player.ONE, 1));
            GameState state = gameWithActive(TurnPhase.MAIN, Player.ONE, Player.ONE, 3, active);

            ValidationResult result = validator.validate(state,
                    new UseAbilityAction(Player.ONE, BoardPosition.active(), "Mystical Fire"));

            assertThat(result.valid()).isFalse();
            assertThat(result.errorMessage()).contains("disabled");
        }
    }

    @Nested
    @DisplayName("await-phase gating y promote/prize/deck-search timing (#543)")
    class AwaitPhaseGatingAndTiming {

        @Test
        @DisplayName("#407 — AWAIT_REPLACEMENT bloquea una acción que no es PROMOTE")
        void awaitReplacementBlocksNonPromote_isInvalid() {
            GameState state = game(TurnPhase.AWAIT_REPLACEMENT, Player.ONE, Player.ONE, 3);

            ValidationResult result = validator.validate(state, new EndTurnAction(Player.ONE));

            assertThat(result.valid()).isFalse();
            assertThat(result.errorMessage()).contains("Esperando elección de Pokémon de reemplazo");
        }

        @Test
        @DisplayName("#409 — AWAIT_PRIZE_SELECTION bloquea una acción que no es TAKE_PRIZE")
        void awaitPrizeSelectionBlocksNonTakePrize_isInvalid() {
            GameState state = game(TurnPhase.AWAIT_PRIZE_SELECTION, Player.ONE, Player.ONE, 3);

            ValidationResult result = validator.validate(state, new EndTurnAction(Player.ONE));

            assertThat(result.valid()).isFalse();
            assertThat(result.errorMessage()).contains("Esperando elección de carta de premio");
        }

        @Test
        @DisplayName("#464 — AWAIT_FORCED_SWITCH bloquea una acción que no es PROMOTE")
        void awaitForcedSwitchBlocksNonPromote_isInvalid() {
            GameState state = game(TurnPhase.AWAIT_FORCED_SWITCH, Player.ONE, Player.ONE, 3);

            ValidationResult result = validator.validate(state, new EndTurnAction(Player.ONE));

            assertThat(result.valid()).isFalse();
            assertThat(result.errorMessage()).contains("Esperando cambio forzado del defensor");
        }

        @Test
        @DisplayName("#464 — AWAIT_DECK_SEARCH bloquea una acción que no es DECK_SEARCH_RESULT")
        void awaitDeckSearchBlocksNonDeckSearch_isInvalid() {
            GameState state = game(TurnPhase.AWAIT_DECK_SEARCH, Player.ONE, Player.ONE, 3);

            ValidationResult result = validator.validate(state, new EndTurnAction(Player.ONE));

            assertThat(result.valid()).isFalse();
            assertThat(result.errorMessage()).contains("Esperando la búsqueda de mazo");
        }

        @Test
        @DisplayName("#464 — PROMOTE de quien debe un cambio forzado (no es el turn-holder) → válida")
        void promoteByOwesForcedSwitchActor_isValid() {
            // Player.TWO está en turno, pero Player.ONE debe el cambio forzado.
            GameState state = game(TurnPhase.AWAIT_FORCED_SWITCH, Player.TWO, Player.TWO, 3);
            state.setPendingForcedSwitch(Player.ONE);
            List<CardInPlay> bench = new ArrayList<>();
            bench.add(settledActive());
            playerStateOf(state, Player.ONE).setBench(bench);

            ValidationResult result = validator.validate(state, new PromoteAction(Player.ONE, 0));

            assertThat(result.valid()).isTrue();
        }

        @Test
        @DisplayName("PROMOTE de un actor que no debe ni reemplazo ni cambio forzado → inválida")
        void promoteWhenActorOwesNeither_isInvalid() {
            // pendingPromotions vacío y pendingForcedSwitch null por defecto.
            GameState state = game(TurnPhase.AWAIT_REPLACEMENT, Player.ONE, Player.ONE, 3);

            ValidationResult result = validator.validate(state, new PromoteAction(Player.TWO, 0));

            assertThat(result.valid()).isFalse();
            assertThat(result.errorMessage()).contains("No te corresponde promover en este momento");
        }

        @Test
        @DisplayName("PROMOTE en una fase que no es de espera → inválida por timing")
        void promoteInNonAwaitPhase_isInvalid() {
            GameState state = game(TurnPhase.MAIN, Player.ONE, Player.ONE, 3);
            state.getPendingPromotions().add(Player.ONE); // pasa la pertenencia

            ValidationResult result = validator.validate(state, new PromoteAction(Player.ONE, 0));

            assertThat(result.valid()).isFalse();
            assertThat(result.errorMessage()).contains("Solo podés promover tras un KO");
        }

        @Test
        @DisplayName("TAKE_PRIZE fuera de AWAIT_PRIZE_SELECTION → inválida por timing")
        void takePrizeOutsideAwaitPrizeSelection_isInvalid() {
            GameState state = game(TurnPhase.MAIN, Player.ONE, Player.ONE, 3);

            ValidationResult result = validator.validate(state, new TakePrizeAction(Player.ONE, 0));

            assertThat(result.valid()).isFalse();
            assertThat(result.errorMessage()).contains("Solo podés tomar un premio tras causar un KO");
        }

        @Test
        @DisplayName("PROMOTE con timing válido en AWAIT_REPLACEMENT → enruta a PromoteRuleValidator (válida)")
        void promoteValidTimingInAwaitReplacement_isValid() {
            GameState state = game(TurnPhase.AWAIT_REPLACEMENT, Player.ONE, Player.ONE, 3);
            state.getPendingPromotions().add(Player.ONE);
            List<CardInPlay> bench = new ArrayList<>();
            bench.add(settledActive());
            playerStateOf(state, Player.ONE).setBench(bench);

            ValidationResult result = validator.validate(state, new PromoteAction(Player.ONE, 0));

            assertThat(result.valid()).isTrue();
        }

        @Test
        @DisplayName("TAKE_PRIZE con timing válido → enruta a TakePrizeRuleValidator (válida)")
        void takePrizeValidTiming_isValid() {
            GameState state = game(TurnPhase.AWAIT_PRIZE_SELECTION, Player.ONE, Player.ONE, 3);
            playerStateOf(state, Player.ONE)
                    .setPrizeCards(List.of(card("prize-1", CardType.POKEMON_BASICO)));

            ValidationResult result = validator.validate(state, new TakePrizeAction(Player.ONE, 0));

            assertThat(result.valid()).isTrue();
        }

        @Test
        @DisplayName("DECK_SEARCH_RESULT con timing válido → enruta a DeckSearchRuleValidator (válida)")
        void deckSearchValidTiming_isValid() {
            GameState state = game(TurnPhase.AWAIT_DECK_SEARCH, Player.ONE, Player.ONE, 3);
            state.setPendingDeckSearch(new ar.edu.utn.frc.tup.piii.engine.effect.DeckSearchSpec(
                    1,
                    ar.edu.utn.frc.tup.piii.engine.effect.CardFilter.any(),
                    ar.edu.utn.frc.tup.piii.engine.effect.SearchDestination.HAND));
            Card deckCard = card("deck-1", CardType.POKEMON_BASICO);
            playerStateOf(state, Player.ONE)
                    .setDeckPile(new java.util.ArrayDeque<>(List.of(deckCard)));

            ValidationResult result = validator.validate(state,
                    new ar.edu.utn.frc.tup.piii.engine.action.DeckSearchResultAction(
                            Player.ONE, List.of("deck-1"), List.of()));

            assertThat(result.valid()).isTrue();
        }

        @Test
        @DisplayName("USE_ABILITY de un actor sin PlayerState (ps == null) → inválida")
        void useAbilityWithoutPlayerState_isInvalid() {
            // El mapa de jugadores omite la clave del actor (Player.ONE), pero
            // currentPlayer = Player.ONE para que pase la capa de pertenencia.
            Map<Player, PlayerState> players = new EnumMap<>(Player.class);
            players.put(Player.TWO, PlayerState.builder().build());
            GameState state = GameState.builder()
                    .matchState(MatchState.ACTIVE)
                    .currentPhase(TurnPhase.MAIN)
                    .currentPlayer(Player.ONE)
                    .startingPlayer(Player.ONE)
                    .turnNumber(3)
                    .players(players)
                    .build();

            ValidationResult result = validator.validate(state,
                    new UseAbilityAction(Player.ONE, BoardPosition.active(), "X"));

            assertThat(result.valid()).isFalse();
            assertThat(result.errorMessage()).contains("No board found for ability actor");
        }
    }

    // ====================================================================
    // helpers
    // ====================================================================

    private static CardInPlay inPlayWithAbility(String abilityName, AbilityType abilityType) {
        Card card = Card.builder()
                .id("ability-card")
                .name("ability-card")
                .type(CardType.POKEMON_BASICO)
                .hp(60)
                .abilities(List.of(Ability.builder()
                        .name(abilityName)
                        .text("ability text")
                        .abilityType(abilityType)
                        .build()))
                .build();
        return CardInPlay.builder()
                .card(card)
                .attachedEnergies(new ArrayList<>())
                .conditions(new ArrayList<>())
                .build();
    }

    private static GameState game(TurnPhase phase, Player current, Player starting, int turnNumber) {
        Map<Player, PlayerState> players = new EnumMap<>(Player.class);
        players.put(Player.ONE, PlayerState.builder().build());
        players.put(Player.TWO, PlayerState.builder().build());
        return GameState.builder()
                .matchState(MatchState.ACTIVE)
                .currentPhase(phase)
                .currentPlayer(current)
                .startingPlayer(starting)
                .turnNumber(turnNumber)
                .players(players)
                .build();
    }

    private static GameState gameWithBench(TurnPhase phase, Player current, Player starting,
                                           int turnNumber, int benchSize) {
        GameState state = game(phase, current, starting, turnNumber);
        List<CardInPlay> bench = new ArrayList<>();
        for (int i = 0; i < benchSize; i++) {
            bench.add(settledActive());
        }
        playerStateOf(state, current).setBench(bench);
        return state;
    }

    private static GameState gameWithActive(TurnPhase phase, Player current, Player starting,
                                            int turnNumber, CardInPlay active) {
        GameState state = game(phase, current, starting, turnNumber);
        playerStateOf(state, current).setActivePokemon(active);
        return state;
    }

    private static GameState gameWithActiveAndBench(TurnPhase phase, Player current, Player starting,
                                                    int turnNumber, CardInPlay active, int benchSize) {
        GameState state = gameWithActive(phase, current, starting, turnNumber, active);
        List<CardInPlay> bench = new ArrayList<>();
        for (int i = 0; i < benchSize; i++) {
            bench.add(settledActive());
        }
        playerStateOf(state, current).setBench(bench);
        return state;
    }

    private static PlayerState playerStateOf(GameState state, Player player) {
        return state.getPlayers().get(player);
    }

    private static Card basicPokemon(String id) {
        return Card.builder()
                .id(id)
                .name(id)
                .type(CardType.POKEMON_BASICO)
                .hp(60)
                .build();
    }

    private static Card card(String id, CardType type) {
        return Card.builder().id(id).name(id).type(type).build();
    }

    private static Card evolutionCard(String id, CardType type, String evolvesFrom) {
        return Card.builder().id(id).name(id).type(type).evolvesFrom(evolvesFrom).build();
    }

    private static Card energyCard(CardType type) {
        return Card.builder().id("energy-" + type).name("energy").type(type).build();
    }

    private static Attack sampleAttack() {
        return Attack.builder().name("scratch").baseDamage(10).build();
    }

    private static CardInPlay healthyActive() {
        return CardInPlay.builder()
                .card(basicPokemon("pikachu"))
                .attachedEnergies(new ArrayList<>())
                .conditions(new ArrayList<>())
                .build();
    }

    private static CardInPlay settledActive() {
        CardInPlay c = healthyActive();
        c.setEnteredPlayThisTurn(false);
        return c;
    }

    /**
     * Active Pokémon with {@code energiesAttached} basic Energies and the given
     * retreat cost. Pass {@code null} as cost to model a card without retreatCost.
     */
    private static CardInPlay pokemonInPlayWithEnergies(int energiesAttached, Integer retreatCost) {
        Card pokemon = Card.builder()
                .id("active")
                .name("active")
                .type(CardType.POKEMON_BASICO)
                .hp(60)
                .retreatCost(retreatCost)
                .build();
        List<Card> energies = new ArrayList<>();
        for (int i = 0; i < energiesAttached; i++) {
            energies.add(energyCard(CardType.ENERGIA_BASICA));
        }
        return CardInPlay.builder()
                .card(pokemon)
                .attachedEnergies(energies)
                .conditions(new ArrayList<>())
                .build();
    }

    private static CardInPlay fairyPokemonInPlay(int energiesAttached, Integer retreatCost) {
        Card pokemon = Card.builder()
                .id("active-fairy")
                .name("active-fairy")
                .type(CardType.POKEMON_BASICO)
                .elementType(ElementType.FAIRY)
                .hp(60)
                .retreatCost(retreatCost)
                .build();
        List<Card> energies = new ArrayList<>();
        for (int i = 0; i < energiesAttached; i++) {
            energies.add(energyCard(CardType.ENERGIA_BASICA));
        }
        return CardInPlay.builder()
                .card(pokemon)
                .attachedEnergies(energies)
                .conditions(new ArrayList<>())
                .build();
    }

    private static StadiumInPlay stadium(String id) {
        return StadiumInPlay.builder()
                .card(Card.builder().id(id).build())
                .owner(Player.ONE)
                .build();
    }
}
