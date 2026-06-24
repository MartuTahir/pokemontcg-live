package ar.edu.utn.frc.tup.piii.services.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.edu.utn.frc.tup.piii.engine.effect.DeckShuffler;
import ar.edu.utn.frc.tup.piii.engine.event.CoinFlipResolvedEvent;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEvent;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.event.MatchSetupCompletedEvent;
import ar.edu.utn.frc.tup.piii.engine.event.MulliganDeclaredEvent;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.CardType;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.MatchState;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import ar.edu.utn.frc.tup.piii.engine.model.state.TurnPhase;
import ar.edu.utn.frc.tup.piii.engine.status.CoinFlipper;
import ar.edu.utn.frc.tup.piii.entities.CardEntity;
import ar.edu.utn.frc.tup.piii.entities.DeckCardEntity;
import ar.edu.utn.frc.tup.piii.entities.DeckEntity;
import ar.edu.utn.frc.tup.piii.entities.match.MatchPlayerEntity;
import ar.edu.utn.frc.tup.piii.entities.match.PlayerSlot;
import ar.edu.utn.frc.tup.piii.match.CardRegistry;
import ar.edu.utn.frc.tup.piii.repositories.match.MatchPlayerRepository;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("RF-01a — MatchSetupService (#303)")
class MatchSetupServiceImplTest {

    private static final Long MATCH_ID = 7L;

    @Mock
    private MatchPlayerRepository matchPlayerRepository;
    @Mock
    private CardRegistry cardRegistry;
    @Mock
    private ar.edu.utn.frc.tup.piii.services.MatchStateService matchStateService;
    @Mock
    private MatchEventPublisher eventPublisher;

    @Captor
    private ArgumentCaptor<GameState> stateCaptor;
    @Captor
    private ArgumentCaptor<MatchEvent> eventCaptor;

    /** Identity shuffler: preserves order, so the deck list drives the draws. */
    private final DeckShuffler identityShuffler = deck -> { /* keep order */ };

    private MatchSetupServiceImpl newService(CoinFlipper flipper) {
        return new MatchSetupServiceImpl(
                matchPlayerRepository, cardRegistry, matchStateService, eventPublisher,
                identityShuffler, flipper);
    }

    // --- Deck building helpers ----------------------------------------------

    /** Builds a CardEntity + Card for the registry stub, returns a 1-copy deck card. */
    private DeckCardEntity card(String id, CardType type) {
        CardEntity entity = CardEntity.builder().id(id).build();
        Card mapped = Card.builder().id(id).type(type).build();
        when(cardRegistry.from(entity)).thenReturn(mapped);
        return DeckCardEntity.builder().card(entity).quantity(1).build();
    }

    private List<DeckCardEntity> nonBasics(String prefix, int n) {
        List<DeckCardEntity> out = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            out.add(card(prefix + i, CardType.ENERGIA_BASICA));
        }
        return out;
    }

    private DeckEntity deckOf(List<DeckCardEntity> cards) {
        return DeckEntity.builder().cards(cards).build();
    }

    private void givenPlayers(DeckEntity p1Deck, DeckEntity p2Deck) {
        when(matchPlayerRepository.findByMatchId(MATCH_ID)).thenReturn(List.of(
                MatchPlayerEntity.builder().slot(PlayerSlot.ONE).deck(p1Deck).build(),
                MatchPlayerEntity.builder().slot(PlayerSlot.TWO).deck(p2Deck).build()));
    }

    /** A 20-card deck whose first 7 (the opening hand) hold `basicsInHand` Basics. */
    private DeckEntity normalDeck(String prefix, int basicsInHand) {
        List<DeckCardEntity> cards = new ArrayList<>();
        for (int i = 0; i < basicsInHand; i++) {
            cards.add(card(prefix + "-basic-" + i, CardType.POKEMON_BASICO));
        }
        cards.addAll(nonBasics(prefix + "-rest-", 20 - basicsInHand));
        return deckOf(cards);
    }

    private GameState runAndCaptureState(CoinFlipper flipper) {
        newService(flipper).run(MATCH_ID);
        verify(matchStateService).persistSnapshot(eq(MATCH_ID), stateCaptor.capture());
        return stateCaptor.getValue();
    }

    private List<MatchEvent> publishedEvents() {
        verify(eventPublisher, org.mockito.Mockito.atLeastOnce()).publish(eventCaptor.capture());
        return eventCaptor.getAllValues();
    }

    // --- Happy path ----------------------------------------------------------

    @Test
    @DisplayName("RF-01a — sin mulligan: Activo + Banca, 6 premios, ACTIVE en turno 1 (DRAW)")
    void happyPath_buildsActiveBenchPrizes_andActivatesTurnOne() {
        // Both hands hold 2 Basics → 1 Active + 1 Bench, no mulligan.
        givenPlayers(normalDeck("p1", 2), normalDeck("p2", 2));

        GameState state = runAndCaptureState(() -> true); // heads → player ONE starts

        assertThat(state.getMatchState()).isEqualTo(MatchState.ACTIVE);
        assertThat(state.getCurrentPlayer()).isEqualTo(Player.ONE);
        assertThat(state.getStartingPlayer()).isEqualTo(Player.ONE);
        assertThat(state.getTurnNumber()).isEqualTo(1);
        assertThat(state.getCurrentPhase()).isEqualTo(TurnPhase.DRAW);

        for (Player p : Player.values()) {
            PlayerState ps = state.getPlayers().get(p);
            assertThat(ps.getActivePokemon()).isNotNull();
            assertThat(ps.getActivePokemon().getCard().getType()).isEqualTo(CardType.POKEMON_BASICO);
            assertThat(ps.getBench()).hasSize(1); // the 2nd Basic
            assertThat(ps.getPrizeCards()).hasSize(6);
            assertThat(ps.getHand()).hasSize(5); // 7 drawn − 2 placed
            assertThat(totalCards(ps)).isEqualTo(20); // nothing created or lost
        }

        // No mulligans declared; only coin flip + completed events.
        List<MatchEvent> events = publishedEvents();
        assertThat(events).noneMatch(e -> e instanceof MulliganDeclaredEvent);
        assertThat(events).anyMatch(e -> e instanceof CoinFlipResolvedEvent);
        assertThat(events).anyMatch(e -> e instanceof MatchSetupCompletedEvent);
    }

    @Test
    @DisplayName("RF-01a — coin flip determinista: cruz hace empezar al jugador DOS")
    void coinFlip_tails_startsPlayerTwo() {
        givenPlayers(normalDeck("p1", 1), normalDeck("p2", 1));

        GameState state = runAndCaptureState(() -> false); // tails → player TWO

        assertThat(state.getStartingPlayer()).isEqualTo(Player.TWO);
        assertThat(state.getCurrentPlayer()).isEqualTo(Player.TWO);
        assertThat(publishedEvents())
                .filteredOn(e -> e instanceof CoinFlipResolvedEvent)
                .singleElement()
                .extracting(e -> ((CoinFlipResolvedEvent) e).startingPlayer())
                .isEqualTo(Player.TWO);
    }

    // --- Mulligan loop -------------------------------------------------------

    @Test
    @DisplayName("RF-01a — mulligan simple: rebaraja, redibuja y el oponente roba +1")
    void singleMulligan_redraws_andOpponentDrawsBonus() {
        // P1: first 7 non-basic (mulligan), then a Basic appears → settles on redraw.
        List<DeckCardEntity> p1 = new ArrayList<>(nonBasics("p1-nobasic-", 7));
        p1.add(card("p1-basic", CardType.POKEMON_BASICO));
        p1.addAll(nonBasics("p1-rest-", 12));
        givenPlayers(deckOf(p1), normalDeck("p2", 2));

        GameState state = runAndCaptureState(() -> true);

        // P1 declared exactly one mulligan, revealing its 7-card hand.
        List<MatchEvent> mulligans = publishedEvents().stream()
                .filter(e -> e instanceof MulliganDeclaredEvent).toList();
        assertThat(mulligans).singleElement()
                .satisfies(e -> {
                    MulliganDeclaredEvent m = (MulliganDeclaredEvent) e;
                    assertThat(m.player()).isEqualTo(Player.ONE);
                    assertThat(m.revealedHand()).hasSize(7);
                });

        // P2 is P1's opponent → draws 1 bonus card on top of its opening hand.
        // P2 hand: (7 + 1 bonus) − 2 placed = 6.
        assertThat(state.getPlayers().get(Player.TWO).getHand()).hasSize(6);
        // P1 settled on the redraw with a single Basic → 1 Active, empty Bench.
        assertThat(state.getPlayers().get(Player.ONE).getActivePokemon()).isNotNull();
        assertThat(state.getPlayers().get(Player.ONE).getBench()).isEmpty();
        assertThat(totalCards(state.getPlayers().get(Player.ONE))).isEqualTo(20);
        assertThat(totalCards(state.getPlayers().get(Player.TWO))).isEqualTo(20);
    }

    @Test
    @DisplayName("RF-01a — mulligan múltiple: 3 mulligans seguidos antes de tener un Básico")
    void tripleMulligan_loopsUntilBasic() {
        // First 21 cards (3×7) non-basic, then a Basic → 3 mulligans.
        List<DeckCardEntity> p1 = new ArrayList<>(nonBasics("p1-nb-", 21));
        p1.add(card("p1-basic", CardType.POKEMON_BASICO));
        p1.addAll(nonBasics("p1-rest-", 13));
        givenPlayers(deckOf(p1), normalDeck("p2", 1));

        runAndCaptureState(() -> true);

        long p1Mulligans = publishedEvents().stream()
                .filter(e -> e instanceof MulliganDeclaredEvent)
                .map(e -> ((MulliganDeclaredEvent) e).player())
                .filter(p -> p == Player.ONE)
                .count();
        assertThat(p1Mulligans).isEqualTo(3);
    }

    @Test
    @DisplayName("RF-01a — mulligan paralelo: ambos jugadores mulliganean y reciben +1 mutuo")
    void parallelMulligan_bothDeclare_bothGetBonus() {
        List<DeckCardEntity> p1 = new ArrayList<>(nonBasics("p1-nb-", 7));
        p1.add(card("p1-basic", CardType.POKEMON_BASICO));
        p1.addAll(nonBasics("p1-rest-", 12));
        List<DeckCardEntity> p2 = new ArrayList<>(nonBasics("p2-nb-", 7));
        p2.add(card("p2-basic", CardType.POKEMON_BASICO));
        p2.addAll(nonBasics("p2-rest-", 12));
        givenPlayers(deckOf(p1), deckOf(p2));

        GameState state = runAndCaptureState(() -> true);

        List<MatchEvent> mulligans = publishedEvents().stream()
                .filter(e -> e instanceof MulliganDeclaredEvent).toList();
        assertThat(mulligans).hasSize(2);
        assertThat(mulligans).anyMatch(e -> ((MulliganDeclaredEvent) e).player() == Player.ONE);
        assertThat(mulligans).anyMatch(e -> ((MulliganDeclaredEvent) e).player() == Player.TWO);

        // Each drew 7 + 1 bonus, then placed its single Basic as Active → hand 7.
        assertThat(state.getPlayers().get(Player.ONE).getHand()).hasSize(7);
        assertThat(state.getPlayers().get(Player.TWO).getHand()).hasSize(7);
    }

    // --- Guard ---------------------------------------------------------------

    @Test
    @DisplayName("Setup exige exactamente 2 jugadores")
    void run_withWrongPlayerCount_throws() {
        // Empty deck on purpose: the service must throw before any deck is built,
        // so we don't stub cardRegistry here (strict stubs would flag it).
        when(matchPlayerRepository.findByMatchId(MATCH_ID)).thenReturn(List.of(
                MatchPlayerEntity.builder().slot(PlayerSlot.ONE)
                        .deck(DeckEntity.builder().build()).build()));

        assertThatThrownBy(() -> newService(() -> true).run(MATCH_ID))
                .isInstanceOf(IllegalStateException.class);

        verify(matchStateService, never()).persistSnapshot(eq(MATCH_ID), org.mockito.ArgumentMatchers.any());
    }

    // --- Helpers -------------------------------------------------------------

    /** Total cards owned by a player across every zone (must stay constant). */
    private static int totalCards(PlayerState ps) {
        Deque<Card> deck = ps.getDeckPile();
        int active = ps.getActivePokemon() == null ? 0 : 1;
        return deck.size() + ps.getHand().size() + ps.getBench().size()
                + ps.getPrizeCards().size() + active;
    }
}
