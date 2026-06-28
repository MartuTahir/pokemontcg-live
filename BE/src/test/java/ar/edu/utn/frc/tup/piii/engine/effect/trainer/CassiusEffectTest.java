package ar.edu.utn.frc.tup.piii.engine.effect.trainer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

import ar.edu.utn.frc.tup.piii.engine.action.TargetRef;
import ar.edu.utn.frc.tup.piii.engine.action.ValidationResult;
import ar.edu.utn.frc.tup.piii.engine.effect.DeckShuffler;
import ar.edu.utn.frc.tup.piii.engine.effect.EffectContext;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.CardType;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Cassius (xy1-115): shuffle 1 of your Pokémon and all cards attached to it back
 * into your deck. Target comes from the {@link EffectContext} (#101), falling
 * back to the Active.
 */
class CassiusEffectTest {

    private final boolean[] shuffled = {false};
    private final DeckShuffler shuffler = deck -> shuffled[0] = true;
    private final CassiusEffect effect = new CassiusEffect(shuffler);

    @Test
    @DisplayName("xy1-115 — declara su id de carta como clave del registry")
    void cardId_isCassius() {
        assertThat(effect.cardId()).isEqualTo("xy1-115");
    }

    @Test
    @DisplayName("xy1-115 — sin target: mezcla el Activo y sus cartas adjuntas al mazo")
    void apply_fallsBackToActive_andShufflesEverythingIn() {
        CardInPlay active = CardInPlay.builder()
                .card(pokemon("xy1-5"))
                .attachedEnergies(new ArrayList<>(List.of(energy("e1"), energy("e2"))))
                .attachedTool(tool("xy1-121"))
                .build();
        PlayerState player = PlayerState.builder()
                .activePokemon(active)
                .bench(new ArrayList<>())
                .deckPile(deck("d1"))
                .build();

        effect.apply(gameWith(player), EffectContext.none());

        assertThat(shuffled[0]).isTrue();
        assertThat(player.getActivePokemon()).as("el Activo queda vacío").isNull();
        assertThat(player.getDeckPile()).extracting(Card::getId)
                .containsExactlyInAnyOrder("d1", "xy1-5", "e1", "e2", "xy1-121");
    }

    @Test
    @DisplayName("xy1-115/#101 — con target de Banca: saca ese Pokémon de la Banca")
    void apply_withBenchTarget_removesBenchedPokemon() {
        CardInPlay active = CardInPlay.builder().card(pokemon("xy1-1")).build();
        CardInPlay benched = CardInPlay.builder()
                .card(pokemon("xy1-9"))
                .attachedEnergies(new ArrayList<>(List.of(energy("e1"))))
                .build();
        PlayerState player = PlayerState.builder()
                .activePokemon(active)
                .bench(new ArrayList<>(List.of(benched)))
                .deckPile(deck())
                .build();

        effect.apply(gameWith(player), EffectContext.of(TargetRef.bench(Player.ONE, 0)));

        assertThat(player.getBench()).isEmpty();
        assertThat(player.getActivePokemon()).as("el Activo no se toca").isSameAs(active);
        assertThat(player.getDeckPile()).extracting(Card::getId)
                .containsExactlyInAnyOrder("xy1-9", "e1");
    }

    @Test
    @DisplayName("xy1-115 — sin Pokémon resoluble: no-op seguro")
    void apply_isSafeNoOp_whenNoTarget() {
        PlayerState player = PlayerState.builder().bench(new ArrayList<>()).deckPile(deck("d1")).build();

        assertThatCode(() -> effect.apply(gameWith(player), EffectContext.none()))
                .doesNotThrowAnyException();
        assertThat(player.getDeckPile()).extracting(Card::getId).containsExactly("d1");
    }

    @Test
    @DisplayName("xy1-115/#535 — sin target y sin Banca: validate rechaza la jugada")
    void validate_rejectsActiveTarget_whenBenchIsEmpty() {
        CardInPlay active = CardInPlay.builder().card(pokemon("xy1-1")).build();
        PlayerState player = PlayerState.builder()
                .activePokemon(active)
                .bench(new ArrayList<>())
                .deckPile(deck())
                .build();

        ValidationResult result = effect.validate(gameWith(player), EffectContext.none());

        assertThat(result.valid()).isFalse();
        assertThat(result.errorMessage())
                .contains("Activo")
                .contains("Banca");
    }

    @Test
    @DisplayName("xy1-115/#535 — target explícito al Activo sin Banca: rechazado")
    void validate_rejectsExplicitActiveTarget_whenBenchIsEmpty() {
        CardInPlay active = CardInPlay.builder().card(pokemon("xy1-1")).build();
        PlayerState player = PlayerState.builder()
                .activePokemon(active)
                .bench(new ArrayList<>())
                .deckPile(deck())
                .build();

        ValidationResult result = effect.validate(
                gameWith(player), EffectContext.of(TargetRef.active(Player.ONE)));

        assertThat(result.valid()).isFalse();
    }

    @Test
    @DisplayName("xy1-115/#535 — Activo con Banca disponible: validate permite la jugada")
    void validate_allowsActiveTarget_whenBenchHasPokemon() {
        CardInPlay active = CardInPlay.builder().card(pokemon("xy1-1")).build();
        CardInPlay benched = CardInPlay.builder().card(pokemon("xy1-9")).build();
        PlayerState player = PlayerState.builder()
                .activePokemon(active)
                .bench(new ArrayList<>(List.of(benched)))
                .deckPile(deck())
                .build();

        ValidationResult result = effect.validate(gameWith(player), EffectContext.none());

        assertThat(result.valid()).isTrue();
    }

    @Test
    @DisplayName("xy1-115/#535 — target de Banca: validate permite aunque la Banca quede vacía")
    void validate_allowsBenchTarget_evenIfBenchBecomesEmpty() {
        CardInPlay active = CardInPlay.builder().card(pokemon("xy1-1")).build();
        CardInPlay benched = CardInPlay.builder().card(pokemon("xy1-9")).build();
        PlayerState player = PlayerState.builder()
                .activePokemon(active)
                .bench(new ArrayList<>(List.of(benched)))
                .deckPile(deck())
                .build();

        ValidationResult result = effect.validate(
                gameWith(player), EffectContext.of(TargetRef.bench(Player.ONE, 0)));

        assertThat(result.valid()).isTrue();
    }

    // ----- helpers -----

    private GameState gameWith(PlayerState current) {
        Map<Player, PlayerState> players = new EnumMap<>(Player.class);
        players.put(Player.ONE, current);
        return GameState.builder().players(players).currentPlayer(Player.ONE).build();
    }

    private static Card pokemon(String id) {
        return Card.builder().id(id).type(CardType.POKEMON_BASICO).build();
    }

    private static Card energy(String id) {
        return Card.builder().id(id).type(CardType.ENERGIA_BASICA).build();
    }

    private static Card tool(String id) {
        return Card.builder().id(id).type(CardType.ENTRENADOR_HERRAMIENTA).build();
    }

    private static Deque<Card> deck(String... ids) {
        Deque<Card> deck = new ArrayDeque<>();
        for (String id : ids) {
            deck.add(Card.builder().id(id).build());
        }
        return deck;
    }
}
