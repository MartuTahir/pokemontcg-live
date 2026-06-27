package ar.edu.utn.frc.tup.piii.services.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.edu.utn.frc.tup.piii.engine.effect.DeckShuffler;
import ar.edu.utn.frc.tup.piii.engine.event.CoinFlipQuestionEvent;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEvent;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.CardType;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.MatchState;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.model.state.SetupPhase;
import ar.edu.utn.frc.tup.piii.engine.status.CoinFlipper;
import ar.edu.utn.frc.tup.piii.entities.CardEntity;
import ar.edu.utn.frc.tup.piii.entities.DeckCardEntity;
import ar.edu.utn.frc.tup.piii.entities.DeckEntity;
import ar.edu.utn.frc.tup.piii.entities.match.MatchPlayerEntity;
import ar.edu.utn.frc.tup.piii.entities.match.PlayerSlot;
import ar.edu.utn.frc.tup.piii.match.CardRegistry;
import ar.edu.utn.frc.tup.piii.match.MatchContext;
import ar.edu.utn.frc.tup.piii.repositories.match.MatchPlayerRepository;
import ar.edu.utn.frc.tup.piii.services.MatchSetupActionService;
import ar.edu.utn.frc.tup.piii.services.MatchStateService;
import ar.edu.utn.frc.tup.piii.services.SetupTimeoutScheduler;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("RF-01a — MatchSetupService.startCoinFlip (#349)")
class MatchSetupServiceImplTest {

    private static final Long MATCH_ID = 7L;

    @Mock private MatchPlayerRepository matchPlayerRepository;
    @Mock private CardRegistry cardRegistry;
    @Mock private MatchStateService matchStateService;
    @Mock private MatchEventPublisher eventPublisher;
    @Mock private SetupTimeoutScheduler timeoutScheduler;
    @Mock private MatchSetupActionService setupActionService;

    @Captor private ArgumentCaptor<GameState> stateCaptor;
    @Captor private ArgumentCaptor<MatchEvent> eventCaptor;

    private final DeckShuffler identityShuffler = deck -> { /* keep order */ };

    @AfterEach
    void clearContext() {
        MatchContext.clear();
    }

    private MatchSetupServiceImpl newService(CoinFlipper flipper) {
        return new MatchSetupServiceImpl(
                matchPlayerRepository, cardRegistry, matchStateService, eventPublisher,
                identityShuffler, flipper, timeoutScheduler, setupActionService);
    }

    // ---- helpers ---------------------------------------------------------------

    private DeckCardEntity card(String id, CardType type) {
        CardEntity entity = CardEntity.builder().id(id).build();
        Card mapped = Card.builder().id(id).type(type).build();
        when(cardRegistry.from(entity)).thenReturn(mapped);
        return DeckCardEntity.builder().card(entity).quantity(1).build();
    }

    private DeckEntity deckOf(List<DeckCardEntity> cards) {
        return DeckEntity.builder().cards(cards).build();
    }

    private DeckEntity normalDeck(String prefix, int size) {
        List<DeckCardEntity> cards = new ArrayList<>();
        for (int i = 0; i < size; i++) {
            cards.add(card(prefix + "-" + i, CardType.POKEMON_BASICO));
        }
        return deckOf(cards);
    }

    private void givenPlayers(DeckEntity p1Deck, DeckEntity p2Deck) {
        when(matchPlayerRepository.findByMatchId(MATCH_ID)).thenReturn(List.of(
                MatchPlayerEntity.builder().slot(PlayerSlot.ONE).deck(p1Deck).build(),
                MatchPlayerEntity.builder().slot(PlayerSlot.TWO).deck(p2Deck).build()));
    }

    private GameState capturedState() {
        verify(matchStateService).persistSnapshot(eq(MATCH_ID), stateCaptor.capture());
        return stateCaptor.getValue();
    }

    // ---- state shape -----------------------------------------------------------

    @Test
    @DisplayName("startCoinFlip → estado SETUP con setupPhase = COIN_FLIP_PENDING")
    void startCoinFlip_setsSetupAndCoinFlipPending() {
        givenPlayers(normalDeck("p1", 5), normalDeck("p2", 5));

        newService(() -> true).startCoinFlip(MATCH_ID);

        GameState state = capturedState();
        assertThat(state.getMatchState()).isEqualTo(MatchState.SETUP);
        assertThat(state.getSetupPhase()).isEqualTo(SetupPhase.COIN_FLIP_PENDING);
        assertThat(state.getCoinFlipChooser()).isNotNull();
    }

    @Test
    @DisplayName("startCoinFlip — coin heads → chooser es Player.ONE")
    void startCoinFlip_heads_chooserIsPlayerOne() {
        givenPlayers(normalDeck("p1", 5), normalDeck("p2", 5));

        newService(() -> true).startCoinFlip(MATCH_ID); // true → ONE

        assertThat(capturedState().getCoinFlipChooser()).isEqualTo(Player.ONE);
    }

    @Test
    @DisplayName("startCoinFlip — coin tails → chooser es Player.TWO")
    void startCoinFlip_tails_chooserIsPlayerTwo() {
        givenPlayers(normalDeck("p1", 5), normalDeck("p2", 5));

        newService(() -> false).startCoinFlip(MATCH_ID); // false → TWO

        assertThat(capturedState().getCoinFlipChooser()).isEqualTo(Player.TWO);
    }

    @Test
    @DisplayName("startCoinFlip → construye el mazo de ambos jugadores")
    void startCoinFlip_buildsDecksForBothPlayers() {
        givenPlayers(normalDeck("p1", 3), normalDeck("p2", 4));

        newService(() -> true).startCoinFlip(MATCH_ID);

        GameState state = capturedState();
        assertThat(state.getPlayers().get(Player.ONE).getDeckPile()).hasSize(3);
        assertThat(state.getPlayers().get(Player.TWO).getDeckPile()).hasSize(4);
    }

    // ---- events ----------------------------------------------------------------

    @Test
    @DisplayName("startCoinFlip → publica CoinFlipQuestionEvent con el chooser correcto")
    void startCoinFlip_publishesCoinFlipQuestionEvent() {
        givenPlayers(normalDeck("p1", 5), normalDeck("p2", 5));

        newService(() -> true).startCoinFlip(MATCH_ID);

        verify(eventPublisher).publish(eventCaptor.capture());
        MatchEvent event = eventCaptor.getValue();
        assertThat(event).isInstanceOf(CoinFlipQuestionEvent.class);
        assertThat(((CoinFlipQuestionEvent) event).chooser()).isEqualTo(Player.ONE);
    }

    // ---- timeout ---------------------------------------------------------------

    @Test
    @DisplayName("startCoinFlip → programa el timeout de 15s para el coin flip")
    void startCoinFlip_schedulesTimeout() {
        givenPlayers(normalDeck("p1", 5), normalDeck("p2", 5));

        newService(() -> true).startCoinFlip(MATCH_ID);

        verify(timeoutScheduler).schedule(eq(MATCH_ID), eq(15L), any());
    }

    // ---- guard -----------------------------------------------------------------

    @Test
    @DisplayName("startCoinFlip con menos de 2 jugadores → IllegalStateException")
    void startCoinFlip_withWrongPlayerCount_throws() {
        when(matchPlayerRepository.findByMatchId(MATCH_ID)).thenReturn(List.of(
                MatchPlayerEntity.builder().slot(PlayerSlot.ONE)
                        .deck(DeckEntity.builder().build()).build()));

        assertThatThrownBy(() -> newService(() -> true).startCoinFlip(MATCH_ID))
                .isInstanceOf(IllegalStateException.class);

        verify(matchStateService, never()).persistSnapshot(eq(MATCH_ID), any());
    }
}
