package ar.edu.utn.frc.tup.piii.engine.validation;

import static org.assertj.core.api.Assertions.assertThat;

import ar.edu.utn.frc.tup.piii.engine.action.DeckSearchResultAction;
import ar.edu.utn.frc.tup.piii.engine.action.TargetRef;
import ar.edu.utn.frc.tup.piii.engine.action.ValidationResult;
import ar.edu.utn.frc.tup.piii.engine.effect.CardFilter;
import ar.edu.utn.frc.tup.piii.engine.effect.DeckSearchSpec;
import ar.edu.utn.frc.tup.piii.engine.effect.SearchDestination;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.CardType;
import ar.edu.utn.frc.tup.piii.engine.model.card.ElementType;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.MatchState;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import ar.edu.utn.frc.tup.piii.engine.model.state.TurnPhase;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * Covers {@link DeckSearchRuleValidator} (#464 Cat. B, issue #543): the
 * resource/board layer that validates a {@link DeckSearchResultAction} against
 * the pending {@link DeckSearchSpec}.
 *
 * <p>Each test starts from a legal baseline (a non-null pending spec with a
 * matching deck) and breaks exactly one thing, so each branch — missing spec,
 * over-count, missing board, card not in deck, filter mismatch, and the four
 * {@link SearchDestination} cases — is exercised in isolation.</p>
 */
class DeckSearchRuleValidatorTest {

    private DeckSearchRuleValidator validator;

    @BeforeEach
    void setUp() {
        validator = new DeckSearchRuleValidator();
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private static GameState game() {
        Map<Player, PlayerState> players = new EnumMap<>(Player.class);
        players.put(Player.ONE, PlayerState.builder().build());
        players.put(Player.TWO, PlayerState.builder().build());
        return GameState.builder()
                .matchState(MatchState.ACTIVE)
                .currentPhase(TurnPhase.AWAIT_DECK_SEARCH)
                .currentPlayer(Player.ONE)
                .startingPlayer(Player.ONE)
                .turnNumber(3)
                .players(players)
                .build();
    }

    private static PlayerState playerStateOf(GameState state, Player p) {
        return state.getPlayers().get(p);
    }

    private static Card pokemon(String id, String name) {
        return Card.builder().id(id).name(name).type(CardType.POKEMON_BASICO).hp(60).build();
    }

    private static Card fairyEnergy(String id) {
        return Card.builder()
                .id(id)
                .name("Fairy Energy")
                .type(CardType.ENERGIA_BASICA)
                .elementType(ElementType.FAIRY)
                .build();
    }

    private static CardInPlay settledActive() {
        CardInPlay c = CardInPlay.builder()
                .card(pokemon("pikachu", "pikachu"))
                .attachedEnergies(new ArrayList<>())
                .conditions(new ArrayList<>())
                .build();
        c.setEnteredPlayThisTurn(false);
        return c;
    }

    // ==================================================================
    // Pre-destination guards
    // ==================================================================

    @Nested
    @DisplayName("guardas previas al destino")
    class PreDestinationGuards {

        @Test
        @DisplayName("#543 — sin búsqueda de mazo pendiente (spec == null) → inválida")
        void noPendingDeckSearch_isInvalid() {
            GameState state = game();

            ValidationResult result = validator.validate(
                    state, new DeckSearchResultAction(Player.ONE, List.of(), List.of()));

            assertThat(result.valid()).isFalse();
            assertThat(result.errorMessage()).contains("No hay búsqueda de mazo pendiente");
        }

        @Test
        @DisplayName("#543 — más cartas que el máximo del spec → inválida")
        void moreCardsThanMaxCount_isInvalid() {
            GameState state = game();
            state.setPendingDeckSearch(
                    new DeckSearchSpec(1, CardFilter.any(), SearchDestination.HAND));
            playerStateOf(state, Player.ONE).setDeckPile(
                    new ArrayDeque<>(List.of(pokemon("a", "Bulbasaur"), pokemon("b", "Charmander"))));

            ValidationResult result = validator.validate(
                    state, new DeckSearchResultAction(Player.ONE, List.of("a", "b"), List.of()));

            assertThat(result.valid()).isFalse();
            assertThat(result.errorMessage()).contains("máximo 1");
        }

        @Test
        @DisplayName("#543 — el actor no tiene tablero (ps == null) → inválida")
        void actorHasNoPlayerState_isInvalid() {
            Map<Player, PlayerState> players = new EnumMap<>(Player.class);
            players.put(Player.ONE, PlayerState.builder().build());
            GameState state = GameState.builder()
                    .matchState(MatchState.ACTIVE)
                    .currentPhase(TurnPhase.AWAIT_DECK_SEARCH)
                    .currentPlayer(Player.TWO)
                    .startingPlayer(Player.ONE)
                    .turnNumber(3)
                    .players(players)
                    .build();
            state.setPendingDeckSearch(
                    new DeckSearchSpec(1, CardFilter.any(), SearchDestination.HAND));

            ValidationResult result = validator.validate(
                    state, new DeckSearchResultAction(Player.TWO, List.of(), List.of()));

            assertThat(result.valid()).isFalse();
            assertThat(result.errorMessage()).contains("No se encontró el tablero del jugador");
        }

        @Test
        @DisplayName("#543 — carta seleccionada que no está en el mazo → inválida")
        void selectedCardNotInDeck_isInvalid() {
            GameState state = game();
            state.setPendingDeckSearch(
                    new DeckSearchSpec(1, CardFilter.any(), SearchDestination.HAND));
            playerStateOf(state, Player.ONE).setDeckPile(
                    new ArrayDeque<>(List.of(pokemon("real", "Bulbasaur"))));

            ValidationResult result = validator.validate(
                    state, new DeckSearchResultAction(Player.ONE, List.of("ghost"), List.of()));

            assertThat(result.valid()).isFalse();
            assertThat(result.errorMessage()).contains("La carta 'ghost' no está en tu mazo");
        }

        @Test
        @DisplayName("#543 — carta presente pero que no cumple el filtro → inválida")
        void selectedCardFailsFilter_isInvalid() {
            GameState state = game();
            state.setPendingDeckSearch(
                    new DeckSearchSpec(1, CardFilter.byName("Charmeleon"), SearchDestination.HAND));
            playerStateOf(state, Player.ONE).setDeckPile(
                    new ArrayDeque<>(List.of(pokemon("bulba", "Bulbasaur"))));

            ValidationResult result = validator.validate(
                    state, new DeckSearchResultAction(Player.ONE, List.of("bulba"), List.of()));

            assertThat(result.valid()).isFalse();
            assertThat(result.errorMessage()).contains("no cumple el filtro de búsqueda");
        }

        @Test
        @DisplayName("#543 — dos ids resuelven a dos cartas distintas (remove drena la copia) → válida")
        void duplicateRemovalResolvesDistinctCards_isValid() {
            GameState state = game();
            state.setPendingDeckSearch(
                    new DeckSearchSpec(2, CardFilter.any(), SearchDestination.HAND));
            playerStateOf(state, Player.ONE).setDeckPile(
                    new ArrayDeque<>(List.of(pokemon("a", "Bulbasaur"), pokemon("b", "Charmander"))));

            ValidationResult result = validator.validate(
                    state, new DeckSearchResultAction(Player.ONE, List.of("a", "b"), List.of()));

            assertThat(result.valid()).isTrue();
        }
    }

    // ==================================================================
    // Destination: HAND / EVOLVE_FROM_DECK
    // ==================================================================

    @Nested
    @DisplayName("destino HAND / EVOLVE_FROM_DECK")
    class SimpleDestinations {

        @Test
        @DisplayName("#543 — destino HAND con carta que cumple el filtro → válida")
        void handDestination_isValid() {
            GameState state = game();
            state.setPendingDeckSearch(
                    new DeckSearchSpec(1, CardFilter.any(), SearchDestination.HAND));
            playerStateOf(state, Player.ONE).setDeckPile(
                    new ArrayDeque<>(List.of(pokemon("a", "Bulbasaur"))));

            ValidationResult result = validator.validate(
                    state, new DeckSearchResultAction(Player.ONE, List.of("a"), List.of()));

            assertThat(result.valid()).isTrue();
        }

        @Test
        @DisplayName("#543 — destino EVOLVE_FROM_DECK con carta que cumple el filtro → válida")
        void evolveFromDeckDestination_isValid() {
            GameState state = game();
            state.setPendingDeckSearch(
                    new DeckSearchSpec(1, CardFilter.any(), SearchDestination.EVOLVE_FROM_DECK));
            playerStateOf(state, Player.ONE).setDeckPile(
                    new ArrayDeque<>(List.of(pokemon("a", "Ivysaur"))));

            ValidationResult result = validator.validate(
                    state, new DeckSearchResultAction(Player.ONE, List.of("a"), List.of()));

            assertThat(result.valid()).isTrue();
        }
    }

    // ==================================================================
    // Destination: BENCH
    // ==================================================================

    @Nested
    @DisplayName("destino BENCH — capacidad de banca")
    class BenchDestination {

        @Test
        @DisplayName("#543 — banca vacía (capacidad 5) con 1 carta → válida")
        void benchWithCapacity_isValid() {
            GameState state = game();
            state.setPendingDeckSearch(
                    new DeckSearchSpec(1, CardFilter.any(), SearchDestination.BENCH));
            playerStateOf(state, Player.ONE).setDeckPile(
                    new ArrayDeque<>(List.of(pokemon("a", "Bulbasaur"))));
            playerStateOf(state, Player.ONE).setBench(new ArrayList<>());

            ValidationResult result = validator.validate(
                    state, new DeckSearchResultAction(Player.ONE, List.of("a"), List.of()));

            assertThat(result.valid()).isTrue();
        }

        @Test
        @DisplayName("#543 — banca llena (capacidad 0) con 1 carta → inválida")
        void benchOverCapacity_isInvalid() {
            GameState state = game();
            state.setPendingDeckSearch(
                    new DeckSearchSpec(1, CardFilter.any(), SearchDestination.BENCH));
            playerStateOf(state, Player.ONE).setDeckPile(
                    new ArrayDeque<>(List.of(pokemon("a", "Bulbasaur"))));
            List<CardInPlay> bench = new ArrayList<>();
            for (int i = 0; i < 5; i++) {
                bench.add(settledActive());
            }
            playerStateOf(state, Player.ONE).setBench(bench);

            ValidationResult result = validator.validate(
                    state, new DeckSearchResultAction(Player.ONE, List.of("a"), List.of()));

            assertThat(result.valid()).isFalse();
            assertThat(result.errorMessage()).contains("No hay espacio suficiente en tu banca");
        }

        @Test
        @DisplayName("#543 — capacidad cuenta slots null (1 null + 1 lleno = capacidad 4) → válida")
        void benchCapacityCountsNullSlots_isValid() {
            GameState state = game();
            state.setPendingDeckSearch(
                    new DeckSearchSpec(1, CardFilter.any(), SearchDestination.BENCH));
            playerStateOf(state, Player.ONE).setDeckPile(
                    new ArrayDeque<>(List.of(pokemon("a", "Bulbasaur"))));
            List<CardInPlay> bench = new ArrayList<>();
            bench.add(null);
            bench.add(settledActive());
            playerStateOf(state, Player.ONE).setBench(bench);

            ValidationResult result = validator.validate(
                    state, new DeckSearchResultAction(Player.ONE, List.of("a"), List.of()));

            assertThat(result.valid()).isTrue();
        }
    }

    // ==================================================================
    // Destination: ATTACH_TO_ANY
    // ==================================================================

    @Nested
    @DisplayName("destino ATTACH_TO_ANY — adjuntamiento de energías")
    class AttachDestination {

        @Test
        @DisplayName("#543 — cantidad de attachTargets distinta a las energías → inválida")
        void mismatchedAttachTargetsCount_isInvalid() {
            GameState state = game();
            state.setPendingDeckSearch(
                    new DeckSearchSpec(1, CardFilter.any(), SearchDestination.ATTACH_TO_ANY));
            playerStateOf(state, Player.ONE).setDeckPile(
                    new ArrayDeque<>(List.of(fairyEnergy("a"))));

            ValidationResult result = validator.validate(
                    state, new DeckSearchResultAction(Player.ONE, List.of("a"), List.of()));

            assertThat(result.valid()).isFalse();
            assertThat(result.errorMessage())
                    .contains("un destino de adjuntamiento por cada energía");
        }

        @Test
        @DisplayName("#543 — destino pertenece al oponente → inválida")
        void attachTargetOwnedByOpponent_isInvalid() {
            GameState state = game();
            state.setPendingDeckSearch(
                    new DeckSearchSpec(1, CardFilter.any(), SearchDestination.ATTACH_TO_ANY));
            playerStateOf(state, Player.ONE).setDeckPile(
                    new ArrayDeque<>(List.of(fairyEnergy("a"))));

            ValidationResult result = validator.validate(
                    state,
                    new DeckSearchResultAction(
                            Player.ONE,
                            List.of("a"),
                            List.of(TargetRef.active(Player.ONE.opponent()))));

            assertThat(result.valid()).isFalse();
            assertThat(result.errorMessage())
                    .contains("Solo podés adjuntar energías a tus propios Pokémon");
        }

        @Test
        @DisplayName("#543 — el slot destino no tiene Pokémon (resolveTarget null) → inválida")
        void attachTargetSlotHasNoPokemon_isInvalid() {
            GameState state = game();
            state.setPendingDeckSearch(
                    new DeckSearchSpec(1, CardFilter.any(), SearchDestination.ATTACH_TO_ANY));
            playerStateOf(state, Player.ONE).setDeckPile(
                    new ArrayDeque<>(List.of(fairyEnergy("a"))));

            ValidationResult result = validator.validate(
                    state,
                    new DeckSearchResultAction(
                            Player.ONE, List.of("a"), List.of(TargetRef.active(Player.ONE))));

            assertThat(result.valid()).isFalse();
            assertThat(result.errorMessage())
                    .contains("El slot destino de adjuntamiento no tiene un Pokémon");
        }

        @Test
        @DisplayName("#543 — energía fairy adjuntada al activo propio → válida")
        void attachToOwnActivePokemon_isValid() {
            GameState state = game();
            state.setPendingDeckSearch(
                    new DeckSearchSpec(1, CardFilter.byBasicEnergyType(ElementType.FAIRY),
                            SearchDestination.ATTACH_TO_ANY));
            playerStateOf(state, Player.ONE).setDeckPile(
                    new ArrayDeque<>(List.of(fairyEnergy("a"))));
            playerStateOf(state, Player.ONE).setActivePokemon(settledActive());

            ValidationResult result = validator.validate(
                    state,
                    new DeckSearchResultAction(
                            Player.ONE, List.of("a"), List.of(TargetRef.active(Player.ONE))));

            assertThat(result.valid()).isTrue();
        }
    }
}
