package ar.edu.utn.frc.tup.piii.engine.validation;

import static org.assertj.core.api.Assertions.assertThat;

import ar.edu.utn.frc.tup.piii.engine.action.PlayTrainerAction;
import ar.edu.utn.frc.tup.piii.engine.action.TargetRef;
import ar.edu.utn.frc.tup.piii.engine.action.ValidationResult;
import ar.edu.utn.frc.tup.piii.engine.effect.EffectContext;
import ar.edu.utn.frc.tup.piii.engine.effect.EffectStrategy;
import ar.edu.utn.frc.tup.piii.engine.effect.TrainerEffectRegistry;
import ar.edu.utn.frc.tup.piii.engine.effect.TrainerEffectStrategy;
import ar.edu.utn.frc.tup.piii.engine.effect.ability.passive.ForestsCurseHook;
import ar.edu.utn.frc.tup.piii.engine.effect.ability.passive.PassiveAbilityRegistry;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Ability;
import ar.edu.utn.frc.tup.piii.engine.model.card.AbilityType;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.CardType;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.MatchState;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import ar.edu.utn.frc.tup.piii.engine.model.state.TurnPhase;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * Dedicated coverage for {@link PlayTrainerRuleValidator} (issue #543).
 *
 * <p>{@link DefaultRuleValidatorTest} already drives the subtype / tool / Evosoda
 * branches THROUGH {@code DefaultRuleValidator}. This file targets the lines the
 * full-stack test does NOT hit:</p>
 * <ul>
 *   <li>the null-card / null-type early return (lines 39-41);</li>
 *   <li>the Forest's Curse (Trevenant, #506) Item-block branch and its
 *       {@code opponentActive == null} false path;</li>
 *   <li>{@code validateCardSpecific} with a non-null {@code TrainerEffectRegistry}
 *       (delegating strategy, non-trainer strategy, registry miss);</li>
 *   <li>the Evosoda explicit-target {@code resolve} path vs the empty-deck guard.</li>
 * </ul>
 *
 * <p>Each test starts from a legal baseline and breaks exactly one thing, so the
 * asserted outcome maps to a single uncovered branch.</p>
 */
class PlayTrainerRuleValidatorTest {

    private static final String EVOSODA_ID = "xy1-116";
    private static final String ITEM_ID = "potion";

    // ====================================================================
    // 1 — null card / null type (early return, lines 39-41)
    // ====================================================================

    @Nested
    @DisplayName("carta de Entrenador ausente (#543, return temprano)")
    class MissingTrainerCard {

        @Test
        @DisplayName("trainerCard null → inválida con mensaje accionable")
        void trainerCardIsNull_isInvalid() {
            PlayTrainerRuleValidator validator = newValidator(Map.of(), null);
            GameState state = game(TurnPhase.MAIN, Player.ONE, Player.ONE, 3);

            ValidationResult result = validator.validate(state,
                    new PlayTrainerAction(Player.ONE, null));

            assertThat(result.valid()).isFalse();
            assertThat(result.errorMessage()).contains("Falta indicar la carta de Entrenador");
        }

        @Test
        @DisplayName("carta sin type (type == null) → inválida con el mismo mensaje")
        void trainerCardHasNullType_isInvalid() {
            PlayTrainerRuleValidator validator = newValidator(Map.of(), null);
            GameState state = game(TurnPhase.MAIN, Player.ONE, Player.ONE, 3);
            Card typeless = Card.builder().id("mystery").name("mystery").build();

            ValidationResult result = validator.validate(state,
                    new PlayTrainerAction(Player.ONE, typeless));

            assertThat(result.valid()).isFalse();
            assertThat(result.errorMessage()).contains("Falta indicar la carta de Entrenador");
        }
    }

    // ====================================================================
    // 2 / 3 — Forest's Curse Item-block branch (#506)
    // ====================================================================

    @Nested
    @DisplayName("Forest's Curse bloquea Objetos del rival (#506)")
    class ForestsCurseItemBlock {

        @Test
        @DisplayName("rival con Trevenant Activo (Forest's Curse) → Objeto inválido")
        void opponentActiveHasForestsCurse_isInvalid() {
            PassiveAbilityRegistry passives =
                    new PassiveAbilityRegistry(Map.of(ForestsCurseHook.ABILITY_NAME, new ForestsCurseHook()));
            PlayTrainerRuleValidator validator = new PlayTrainerRuleValidator(passives, null);

            GameState state = game(TurnPhase.MAIN, Player.ONE, Player.ONE, 3);
            playerStateOf(state, Player.TWO).setActivePokemon(trevenant());

            ValidationResult result = validator.validate(state,
                    new PlayTrainerAction(Player.ONE, card(ITEM_ID, CardType.ENTRENADOR_OBJETO)));

            assertThat(result.valid()).isFalse();
            assertThat(result.errorMessage()).contains("Forest's Curse");
        }

        @Test
        @DisplayName("rival sin Pokémon Activo → no se evalúa el bloqueo, Objeto válido")
        void opponentHasNoActive_isValid() {
            PassiveAbilityRegistry passives =
                    new PassiveAbilityRegistry(Map.of(ForestsCurseHook.ABILITY_NAME, new ForestsCurseHook()));
            PlayTrainerRuleValidator validator = new PlayTrainerRuleValidator(passives, null);

            // No active Pokemon set for Player.TWO → opponentActive == null branch.
            GameState state = game(TurnPhase.MAIN, Player.ONE, Player.ONE, 3);

            ValidationResult result = validator.validate(state,
                    new PlayTrainerAction(Player.ONE, card(ITEM_ID, CardType.ENTRENADOR_OBJETO)));

            assertThat(result.valid()).isTrue();
            assertThat(result.errorMessage()).isNull();
        }
    }

    // ====================================================================
    // 4 / 5 — validateCardSpecific against a non-null TrainerEffectRegistry
    // ====================================================================

    @Nested
    @DisplayName("validateCardSpecific con effectRegistry no nulo (#535)")
    class CardSpecificDelegation {

        @Test
        @DisplayName("strategy de Entrenador rechaza → propaga su mensaje")
        void trainerStrategyRejects_isInvalid() {
            String rejection = "No podés mandar el Activo al mazo sin Banca.";
            TrainerEffectStrategy strategy = rejectingTrainerStrategy(ITEM_ID, rejection);
            TrainerEffectRegistry registry = registryOf(ITEM_ID, strategy);
            PlayTrainerRuleValidator validator =
                    new PlayTrainerRuleValidator(new PassiveAbilityRegistry(Map.of()), registry);

            GameState state = game(TurnPhase.MAIN, Player.ONE, Player.ONE, 3);

            ValidationResult result = validator.validate(state,
                    new PlayTrainerAction(Player.ONE, card(ITEM_ID, CardType.ENTRENADOR_OBJETO)));

            assertThat(result.valid()).isFalse();
            assertThat(result.errorMessage()).isEqualTo(rejection);
        }

        @Test
        @DisplayName("strategy presente pero NO es TrainerEffectStrategy → válida (cae a ok)")
        void strategyIsNotTrainerEffect_isValid() {
            // A bare EffectStrategy (e.g. an attack effect) is registered, not a
            // TrainerEffectStrategy → the instanceof guard fails and we fall through to ok().
            EffectStrategy nonTrainer = (s, ctx) -> { /* no-op apply */ };
            TrainerEffectRegistry registry = registryOf(ITEM_ID, nonTrainer);
            PlayTrainerRuleValidator validator =
                    new PlayTrainerRuleValidator(new PassiveAbilityRegistry(Map.of()), registry);

            GameState state = game(TurnPhase.MAIN, Player.ONE, Player.ONE, 3);

            ValidationResult result = validator.validate(state,
                    new PlayTrainerAction(Player.ONE, card(ITEM_ID, CardType.ENTRENADOR_OBJETO)));

            assertThat(result.valid()).isTrue();
            assertThat(result.errorMessage()).isNull();
        }

        @Test
        @DisplayName("registry sin strategy para el id → válida (Optional.empty)")
        void strategyMissingForCardId_isValid() {
            TrainerEffectRegistry registry = cardId -> Optional.empty();
            PlayTrainerRuleValidator validator =
                    new PlayTrainerRuleValidator(new PassiveAbilityRegistry(Map.of()), registry);

            GameState state = game(TurnPhase.MAIN, Player.ONE, Player.ONE, 3);

            ValidationResult result = validator.validate(state,
                    new PlayTrainerAction(Player.ONE, card(ITEM_ID, CardType.ENTRENADOR_OBJETO)));

            assertThat(result.valid()).isTrue();
        }
    }

    // ====================================================================
    // 6 / 7 — Evosoda (xy1-116) target resolution + deck guard (#538)
    // ====================================================================

    @Nested
    @DisplayName("Evosoda (xy1-116) — resolución de target y mazo (#538)")
    class Evosoda {

        @Test
        @DisplayName("target explícito resuelto + evolución compatible en mazo → válida")
        void explicitTargetResolvesAndDeckHasEvolution_isValid() {
            PlayTrainerRuleValidator validator = newValidator(Map.of(), null);
            CardInPlay charmander = settled("Charmander");
            GameState state = gameWithActive(TurnPhase.MAIN, Player.ONE, Player.ONE, 3, charmander);
            playerStateOf(state, Player.ONE)
                    .setDeckPile(deckWith(evolutionOf("Charmeleon", "Charmander")));

            // Explicit TargetRef.active(actor) exercises the EffectContext.resolve path
            // (lines 120-122), distinct from the fallback-to-active branch.
            ValidationResult result = validator.validate(state,
                    new PlayTrainerAction(Player.ONE, evosoda(),
                            List.of(TargetRef.active(Player.ONE))));

            assertThat(result.valid()).isTrue();
            assertThat(result.errorMessage()).isNull();
        }

        @Test
        @DisplayName("target asentado pero mazo vacío → sin evolución, inválida")
        void targetSettledButDeckEmpty_isInvalid() {
            PlayTrainerRuleValidator validator = newValidator(Map.of(), null);
            CardInPlay charmander = settled("Charmander");
            GameState state = gameWithActive(TurnPhase.MAIN, Player.ONE, Player.ONE, 3, charmander);
            playerStateOf(state, Player.ONE).setDeckPile(deckWith()); // empty deck → stream finds nothing

            ValidationResult result = validator.validate(state,
                    new PlayTrainerAction(Player.ONE, evosoda(),
                            List.of(TargetRef.active(Player.ONE))));

            assertThat(result.valid()).isFalse();
            assertThat(result.errorMessage()).contains("evolución");
        }
    }

    // ====================================================================
    // helpers
    // ====================================================================

    private static PlayTrainerRuleValidator newValidator(Map<String, ar.edu.utn.frc.tup.piii.engine.effect.ability.passive.PassiveAbilityHook> passives,
                                                         TrainerEffectRegistry registry) {
        return new PlayTrainerRuleValidator(new PassiveAbilityRegistry(passives), registry);
    }

    private static TrainerEffectStrategy rejectingTrainerStrategy(String cardId, String message) {
        return new TrainerEffectStrategy() {
            @Override
            public String cardId() {
                return cardId;
            }

            @Override
            public void apply(GameState state, EffectContext context) {
                // no-op: only validate() matters for this test
            }

            @Override
            public ValidationResult validate(GameState state, EffectContext context) {
                return ValidationResult.invalid(message);
            }
        };
    }

    private static TrainerEffectRegistry registryOf(String cardId, EffectStrategy strategy) {
        return id -> cardId.equals(id) ? Optional.of(strategy) : Optional.empty();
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

    private static GameState gameWithActive(TurnPhase phase, Player current, Player starting,
                                            int turnNumber, CardInPlay active) {
        GameState state = game(phase, current, starting, turnNumber);
        playerStateOf(state, current).setActivePokemon(active);
        return state;
    }

    private static PlayerState playerStateOf(GameState state, Player player) {
        return state.getPlayers().get(player);
    }

    private static Card card(String id, CardType type) {
        return Card.builder().id(id).name(id).type(type).build();
    }

    /** Trevenant Active carrying the Forest's Curse PASSIVE ability so the hook is found. */
    private static CardInPlay trevenant() {
        Card card = Card.builder()
                .id("xy1-55")
                .name("Trevenant")
                .type(CardType.POKEMON_FASE_1)
                .hp(110)
                .abilities(List.of(Ability.builder()
                        .name(ForestsCurseHook.ABILITY_NAME)
                        .text("Opponent cannot play Item cards while Trevenant is Active")
                        .abilityType(AbilityType.PASSIVE)
                        .build()))
                .build();
        return CardInPlay.builder()
                .card(card)
                .attachedEnergies(new ArrayList<>())
                .conditions(new ArrayList<>())
                .build();
    }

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
