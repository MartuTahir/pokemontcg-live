package ar.edu.utn.frc.tup.piii.engine.effect;

import static org.assertj.core.api.Assertions.assertThat;

import ar.edu.utn.frc.tup.piii.engine.action.TargetRef;
import ar.edu.utn.frc.tup.piii.engine.action.ValidationResult;
import ar.edu.utn.frc.tup.piii.engine.effect.trainer.FairyGardenEffect;
import ar.edu.utn.frc.tup.piii.engine.effect.trainer.MuscleBandEffect;
import ar.edu.utn.frc.tup.piii.engine.effect.trainer.ProfessorSycamoreEffect;
import ar.edu.utn.frc.tup.piii.engine.effect.trainer.SuperPotionEffect;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEvent;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEventListener;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.event.PlayCardEvent;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.CardType;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.MatchState;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import ar.edu.utn.frc.tup.piii.engine.model.state.StadiumInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.state.TurnPhase;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Drives {@link TrainerEffectExecutor} (RF-02): it resolves the strategy from the
 * registry, applies it, and records the play with the per-turn bookkeeping that is
 * identical per Trainer subtype. Each test pins one subtype's contract plus the
 * unknown-card error path.
 */
class TrainerEffectExecutorTest {

    private TrainerEffectExecutor executor;
    private RecordingEventPublisher publisher;

    @BeforeEach
    void setUp() {
        TrainerEffectRegistry registry = new DefaultTrainerEffectRegistry(List.of(
                new ProfessorSycamoreEffect(),
                new SuperPotionEffect(),
                new MuscleBandEffect(),
                new FairyGardenEffect()));
        publisher = new RecordingEventPublisher();
        executor = new TrainerEffectExecutor(registry, publisher);
    }

    @Test
    @DisplayName("RF-02 — carta sin estrategia registrada: error claro, no rompe el engine")
    void execute_unknownCard_returnsClearError() {
        GameState state = gameWith(activePlayer(), activePlayer());
        Card unknown = trainer("xy1-000", CardType.ENTRENADOR_OBJETO);

        ValidationResult result = executor.execute(state, unknown);

        assertThat(result.valid()).isFalse();
        assertThat(result.errorMessage()).contains("xy1-000");
    }

    @Test
    @DisplayName("RF-02 — carta nula o sin id: error claro")
    void execute_nullCard_returnsClearError() {
        GameState state = gameWith(activePlayer(), activePlayer());

        assertThat(executor.execute(state, null).valid()).isFalse();
        assertThat(executor.execute(state, Card.builder().build()).valid()).isFalse();
    }

    @Test
    @DisplayName("RF-02 — Partidario (Sycamore): aplica el efecto y marca el flag 1/turno")
    void execute_supporter_appliesEffectAndMarksFlag() {
        PlayerState current = activePlayer();
        current.setHand(new ArrayList<>(List.of(card("xy1-10"), card("xy1-11"))));
        current.setDeckPile(new ArrayDeque<>(deck(8)));
        GameState state = gameWith(current, activePlayer());

        ValidationResult result = executor.execute(state, trainer("xy1-122", CardType.ENTRENADOR_PARTIDARIO));

        assertThat(result.valid()).isTrue();
        assertThat(current.getHand()).hasSize(7);
        assertThat(current.getDiscardPile()).extracting(Card::getId).contains("xy1-10", "xy1-11");
        assertThat(current.isSupporterPlayedThisTurn()).isTrue();
    }

    @Test
    @DisplayName("RF-02 — Estadio (Fairy Garden): reemplaza el propio, lo descarta al descarte propio y marca el flag")
    void execute_stadium_replacesOwnPrevious_discardsToOwnPile() {
        PlayerState current = activePlayer();
        GameState state = gameWith(current, activePlayer());
        Card previousStadium = trainer("xy1-130", CardType.ENTRENADOR_ESTADIO);
        state.setSharedField(StadiumInPlay.builder()
                .card(previousStadium)
                .owner(Player.ONE)
                .build());
        Card fairyGarden = trainer("xy1-117", CardType.ENTRENADOR_ESTADIO);

        ValidationResult result = executor.execute(state, fairyGarden);

        assertThat(result.valid()).isTrue();
        assertThat(state.getSharedField().getCard()).isSameAs(fairyGarden);
        assertThat(state.getSharedField().getOwner()).isEqualTo(Player.ONE);
        assertThat(current.getDiscardPile()).containsExactly(previousStadium);
        assertThat(current.isStadiumPlayedThisTurn()).isTrue();
    }

    @Test
    @DisplayName("RF-02/#100 — Estadio del rival reemplazado: cae en el descarte DEL RIVAL, no del jugador actual")
    void execute_stadium_replacesRivals_discardsToRivalsPile() {
        PlayerState current = activePlayer();
        PlayerState rival = activePlayer();
        GameState state = gameWith(current, rival);
        Card rivalsStadium = trainer("xy1-130", CardType.ENTRENADOR_ESTADIO);
        state.setSharedField(StadiumInPlay.builder()
                .card(rivalsStadium)
                .owner(Player.TWO)
                .build());
        Card fairyGarden = trainer("xy1-117", CardType.ENTRENADOR_ESTADIO);

        ValidationResult result = executor.execute(state, fairyGarden);

        assertThat(result.valid()).isTrue();
        assertThat(rival.getDiscardPile())
                .as("el Estadio descartado vuelve al descarte de su dueño real (#100)")
                .containsExactly(rivalsStadium);
        assertThat(current.getDiscardPile()).isEmpty();
        assertThat(state.getSharedField().getCard()).isSameAs(fairyGarden);
        assertThat(state.getSharedField().getOwner())
                .as("el nuevo Estadio queda registrado a nombre de quien lo jugó")
                .isEqualTo(Player.ONE);
        assertThat(current.isStadiumPlayedThisTurn()).isTrue();
    }

    @Test
    @DisplayName("RF-02 — Estadio sin uno previo: solo lo coloca con su dueño, no descarta nada")
    void execute_stadium_withNoPrevious_justPlaces() {
        PlayerState current = activePlayer();
        PlayerState rival = activePlayer();
        GameState state = gameWith(current, rival);
        Card fairyGarden = trainer("xy1-117", CardType.ENTRENADOR_ESTADIO);

        executor.execute(state, fairyGarden);

        assertThat(state.getSharedField().getCard()).isSameAs(fairyGarden);
        assertThat(state.getSharedField().getOwner()).isEqualTo(Player.ONE);
        assertThat(current.getDiscardPile()).isEmpty();
        assertThat(rival.getDiscardPile()).isEmpty();
        assertThat(current.isStadiumPlayedThisTurn()).isTrue();
    }

    @Test
    @DisplayName("RF-02 — Herramienta (Muscle Band): se adjunta al Activo, sin límite por turno")
    void execute_tool_attachesToActive_noTurnFlag() {
        PlayerState current = activePlayer();
        GameState state = gameWith(current, activePlayer());
        Card muscleBand = trainer("xy1-121", CardType.ENTRENADOR_HERRAMIENTA);

        ValidationResult result = executor.execute(state, muscleBand);

        assertThat(result.valid()).isTrue();
        assertThat(current.getActivePokemon().getAttachedTool()).isSameAs(muscleBand);
        assertThat(current.isSupporterPlayedThisTurn()).isFalse();
        assertThat(current.isStadiumPlayedThisTurn()).isFalse();
    }

    @Test
    @DisplayName("RF-02 / #107 — Herramienta con target a Banca: se adjunta al Pokémon de Banca elegido")
    void execute_tool_withBenchTarget_attachesToBench() {
        PlayerState current = activePlayer();
        CardInPlay benched = CardInPlay.builder().card(card("xy1-2")).build();
        current.getBench().add(benched);
        GameState state = gameWith(current, activePlayer());
        Card muscleBand = trainer("xy1-121", CardType.ENTRENADOR_HERRAMIENTA);

        ValidationResult result = executor.execute(state, muscleBand,
                EffectContext.of(TargetRef.bench(Player.ONE, 0)));

        assertThat(result.valid()).isTrue();
        assertThat(benched.getAttachedTool()).isSameAs(muscleBand);
        assertThat(current.getActivePokemon().getAttachedTool()).isNull();
    }

    @Test
    @DisplayName("#107 — target declarado pero no resoluble: la Tool no cae silenciosamente al Activo")
    void execute_tool_withUnresolvableTarget_doesNotAttach() {
        PlayerState current = activePlayer(); // Active sin tool, bench vacía
        GameState state = gameWith(current, activePlayer());
        Card muscleBand = trainer("xy1-121", CardType.ENTRENADOR_HERRAMIENTA);

        ValidationResult result = executor.execute(state, muscleBand,
                EffectContext.of(TargetRef.bench(Player.ONE, 0))); // bench vacía → unresolvable

        assertThat(result.valid()).isTrue();
        assertThat(current.getActivePokemon().getAttachedTool()).isNull();
    }

    @Test
    @DisplayName("#101 — el contexto con targets elegidos llega intacto a la strategy")
    void execute_forwardsEffectContextToStrategy() {
        ContextRecordingStrategy recording = new ContextRecordingStrategy();
        TrainerEffectExecutor recordingExecutor =
                new TrainerEffectExecutor(new DefaultTrainerEffectRegistry(List.of(recording)),
                        new RecordingEventPublisher());
        GameState state = gameWith(activePlayer(), activePlayer());
        EffectContext context = EffectContext.of(TargetRef.bench(Player.ONE, 0));

        ValidationResult result = recordingExecutor.execute(
                state, trainer("xy1-999", CardType.ENTRENADOR_OBJETO), context);

        assertThat(result.valid()).isTrue();
        assertThat(recording.received).isSameAs(context);
    }

    @Test
    @DisplayName("#101 — la sobrecarga sin contexto delega con EffectContext.none()")
    void execute_withoutContext_usesNone() {
        ContextRecordingStrategy recording = new ContextRecordingStrategy();
        TrainerEffectExecutor recordingExecutor =
                new TrainerEffectExecutor(new DefaultTrainerEffectRegistry(List.of(recording)),
                        new RecordingEventPublisher());
        GameState state = gameWith(activePlayer(), activePlayer());

        recordingExecutor.execute(state, trainer("xy1-999", CardType.ENTRENADOR_OBJETO));

        assertThat(recording.received).isSameAs(EffectContext.none());
    }

    @Test
    @DisplayName("RF-02 — Objeto (Super Potion): aplica el efecto y NO marca flag (ilimitado)")
    void execute_item_appliesEffectAndSetsNoFlag() {
        PlayerState current = activePlayer();
        current.getActivePokemon().setDamageCounters(8);
        current.getActivePokemon().setAttachedEnergies(new ArrayList<>(List.of(energy("xy1-90"))));
        GameState state = gameWith(current, activePlayer());

        ValidationResult result = executor.execute(state, trainer("xy1-128", CardType.ENTRENADOR_OBJETO));

        assertThat(result.valid()).isTrue();
        assertThat(current.getActivePokemon().getDamageCounters()).isEqualTo(2); // 8 - 6
        assertThat(current.getActivePokemon().getAttachedEnergies()).isEmpty();
        // El Objeto jugado también cae al descarte además de la energía que descarta su efecto (#412).
        assertThat(current.getDiscardPile()).extracting(Card::getId)
                .containsExactlyInAnyOrder("xy1-90", "xy1-128");
        assertThat(current.isSupporterPlayedThisTurn()).isFalse();
        assertThat(current.isStadiumPlayedThisTurn()).isFalse();
    }

    @Test
    @DisplayName("#412 — Partidario (Sycamore) que está en la mano: sale de la mano y aparece UNA sola vez en descartes")
    void execute_supporterInHand_leavesHandAndDiscardsOnce() {
        PlayerState current = activePlayer();
        Card sycamore = trainer("xy1-122", CardType.ENTRENADOR_PARTIDARIO);
        current.setHand(new ArrayList<>(List.of(sycamore, card("xy1-10"), card("xy1-11"))));
        current.setDeckPile(new ArrayDeque<>(deck(8)));
        GameState state = gameWith(current, activePlayer());

        executor.execute(state, sycamore);

        assertThat(current.getHand()).doesNotContain(sycamore);
        assertThat(current.getDiscardPile())
                .as("aunque el efecto de Sycamore descarta toda la mano, la carta jugada no se duplica")
                .filteredOn(c -> "xy1-122".equals(c.getId())).hasSize(1);
        assertThat(current.getDiscardPile()).extracting(Card::getId)
                .contains("xy1-122", "xy1-10", "xy1-11");
    }

    @Test
    @DisplayName("#412 — Objeto jugado: sale de la mano y va al descarte")
    void execute_item_leavesHandAndGoesToDiscard() {
        PlayerState current = activePlayer();
        Card potion = trainer("xy1-128", CardType.ENTRENADOR_OBJETO);
        current.getActivePokemon().setDamageCounters(8);
        current.getActivePokemon().setAttachedEnergies(new ArrayList<>(List.of(energy("xy1-90"))));
        current.setHand(new ArrayList<>(List.of(potion)));
        GameState state = gameWith(current, activePlayer());

        executor.execute(state, potion);

        assertThat(current.getHand()).isEmpty();
        assertThat(current.getDiscardPile()).extracting(Card::getId).contains("xy1-128");
    }

    @Test
    @DisplayName("#412 — Estadio jugado: sale de la mano, va al campo compartido y NO al descarte")
    void execute_stadium_leavesHandNotDiscard() {
        PlayerState current = activePlayer();
        Card fairyGarden = trainer("xy1-117", CardType.ENTRENADOR_ESTADIO);
        current.setHand(new ArrayList<>(List.of(fairyGarden)));
        GameState state = gameWith(current, activePlayer());

        executor.execute(state, fairyGarden);

        assertThat(current.getHand()).isEmpty();
        assertThat(current.getDiscardPile()).isEmpty();
        assertThat(state.getSharedField().getCard()).isSameAs(fairyGarden);
    }

    @Test
    @DisplayName("#412 — Herramienta jugada: sale de la mano, se adjunta y NO va al descarte")
    void execute_tool_leavesHandNotDiscard() {
        PlayerState current = activePlayer();
        Card muscleBand = trainer("xy1-121", CardType.ENTRENADOR_HERRAMIENTA);
        current.setHand(new ArrayList<>(List.of(muscleBand)));
        GameState state = gameWith(current, activePlayer());

        executor.execute(state, muscleBand);

        assertThat(current.getHand()).isEmpty();
        assertThat(current.getDiscardPile()).isEmpty();
        assertThat(current.getActivePokemon().getAttachedTool()).isSameAs(muscleBand);
    }

    @Test
    @DisplayName("#402 — publica PLAY_CARD con id/nombre de la carta jugada y el nombre del Pokémon objetivo")
    void execute_publishesPlayCardEvent() {
        PlayerState current = activePlayer();
        current.setActivePokemon(CardInPlay.builder()
                .card(Card.builder().id("xy1-1").name("Charmander").build())
                .build());
        current.getActivePokemon().setDamageCounters(8);
        current.getActivePokemon().setAttachedEnergies(new ArrayList<>(List.of(energy("xy1-90"))));
        GameState state = gameWith(current, activePlayer());

        Card superPotion = Card.builder()
                .id("xy1-128").name("Super Potion").type(CardType.ENTRENADOR_OBJETO).build();
        executor.execute(state, superPotion, EffectContext.of(TargetRef.active(Player.ONE)));

        PlayCardEvent event = (PlayCardEvent) publisher.events.stream()
                .filter(PlayCardEvent.class::isInstance).findFirst().orElseThrow();
        assertThat(event.actor()).isEqualTo(Player.ONE);
        assertThat(event.cardId()).isEqualTo("xy1-128");
        assertThat(event.cardName()).isEqualTo("Super Potion");
        assertThat(event.targetCardName()).isEqualTo("Charmander");
    }

    @Test
    @DisplayName("#402 — la narración del PLAY_CARD para cartas sin target deja `targetCardName` en null pero conserva cardName")
    void execute_targetlessCard_publishesEventWithoutTargetName() {
        PlayerState current = activePlayer();
        current.setHand(new ArrayList<>(List.of(card("xy1-10"), card("xy1-11"))));
        current.setDeckPile(new ArrayDeque<>(deck(8)));
        GameState state = gameWith(current, activePlayer());

        Card sycamore = Card.builder()
                .id("xy1-122").name("Professor Sycamore").type(CardType.ENTRENADOR_PARTIDARIO).build();
        executor.execute(state, sycamore);

        PlayCardEvent event = (PlayCardEvent) publisher.events.stream()
                .filter(PlayCardEvent.class::isInstance).findFirst().orElseThrow();
        assertThat(event.cardId()).isEqualTo("xy1-122");
        assertThat(event.cardName()).isEqualTo("Professor Sycamore");
        assertThat(event.targetCardName()).isNull();
    }

    // ----- helpers -----

    /** Trainer strategy double that captures the context the executor hands it (#101). */
    private static final class ContextRecordingStrategy implements TrainerEffectStrategy {
        private EffectContext received;

        @Override
        public String cardId() {
            return "xy1-999";
        }

        @Override
        public void apply(GameState state, EffectContext context) {
            this.received = context;
        }
    }

    /** Test double that captures every event published by the executor (#402). */
    private static final class RecordingEventPublisher implements MatchEventPublisher {
        final List<MatchEvent> events = new ArrayList<>();

        @Override
        public void register(MatchEventListener listener) {
            // not used by these tests
        }

        @Override
        public void publish(MatchEvent event) {
            events.add(event);
        }
    }

    private PlayerState activePlayer() {
        return PlayerState.builder()
                .activePokemon(CardInPlay.builder().card(card("xy1-1")).build())
                .bench(new ArrayList<>())
                .hand(new ArrayList<>())
                .deckPile(new ArrayDeque<>())
                .discardPile(new ArrayList<>())
                .prizeCards(new ArrayList<>())
                .build();
    }

    private GameState gameWith(PlayerState one, PlayerState two) {
        Map<Player, PlayerState> players = new EnumMap<>(Player.class);
        players.put(Player.ONE, one);
        players.put(Player.TWO, two);
        return GameState.builder()
                .players(players)
                .matchState(MatchState.ACTIVE)
                .currentPhase(TurnPhase.MAIN)
                .currentPlayer(Player.ONE)
                .startingPlayer(Player.ONE)
                .turnNumber(3)
                .build();
    }

    private List<Card> deck(int size) {
        return IntStream.range(0, size).mapToObj(i -> card("xy1-d" + i)).collect(Collectors.toList());
    }

    private Card trainer(String id, CardType type) {
        return Card.builder().id(id).type(type).build();
    }

    private Card energy(String id) {
        return Card.builder().id(id).type(CardType.ENERGIA_BASICA).build();
    }

    private Card card(String id) {
        return Card.builder().id(id).build();
    }
}
