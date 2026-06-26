package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.engine.effect.DeckShuffler;
import ar.edu.utn.frc.tup.piii.engine.event.CoinFlipQuestionEvent;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEvent;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.MatchState;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import ar.edu.utn.frc.tup.piii.engine.model.state.SetupPhase;
import ar.edu.utn.frc.tup.piii.engine.status.CoinFlipper;
import ar.edu.utn.frc.tup.piii.entities.DeckCardEntity;
import ar.edu.utn.frc.tup.piii.entities.DeckEntity;
import ar.edu.utn.frc.tup.piii.entities.match.MatchPlayerEntity;
import ar.edu.utn.frc.tup.piii.entities.match.PlayerSlot;
import ar.edu.utn.frc.tup.piii.match.CardRegistry;
import ar.edu.utn.frc.tup.piii.match.MatchContext;
import ar.edu.utn.frc.tup.piii.repositories.match.MatchPlayerRepository;
import ar.edu.utn.frc.tup.piii.services.MatchSetupActionService;
import ar.edu.utn.frc.tup.piii.services.MatchSetupService;
import ar.edu.utn.frc.tup.piii.services.MatchStateService;
import ar.edu.utn.frc.tup.piii.services.SetupTimeoutScheduler;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.EnumMap;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * RF-01a interactive setup — Step 1 (#349). See {@link MatchSetupService}.
 *
 * <p>Builds and shuffles both decks, creates the initial {@link GameState}
 * with {@code setupPhase = COIN_FLIP_PENDING}, persists it, publishes
 * {@code COIN_FLIP_QUESTION} to the randomly chosen player and schedules the
 * 15 s timeout. The match stays in {@code SETUP} status; subsequent interactive
 * steps (CHOOSE_SIDE → CHOOSE_STARTER → PLACE_ACTIVE_SETUP) are handled by
 * {@link MatchSetupActionService}.</p>
 */
@Service
@RequiredArgsConstructor
public class MatchSetupServiceImpl implements MatchSetupService {

    private static final long COIN_FLIP_TIMEOUT_S = 15L;

    private final MatchPlayerRepository matchPlayerRepository;
    private final CardRegistry cardRegistry;
    private final MatchStateService matchStateService;
    private final MatchEventPublisher eventPublisher;
    private final DeckShuffler deckShuffler;
    private final CoinFlipper coinFlipper;
    private final SetupTimeoutScheduler timeoutScheduler;
    private final MatchSetupActionService setupActionService;

    @Override
    public void startCoinFlip(Long matchId) {
        Map<Player, MatchPlayerEntity> players = loadPlayers(matchId);

        Map<Player, PlayerState> states = new EnumMap<>(Player.class);
        for (Player player : Player.values()) {
            PlayerState ps = PlayerState.builder()
                    .deckPile(buildDeck(players.get(player).getDeck()))
                    .build();
            deckShuffler.shuffle(ps.getDeckPile());
            states.put(player, ps);
        }

        Player chooser = coinFlipper.flip() ? Player.ONE : Player.TWO;

        GameState state = GameState.builder()
                .matchState(MatchState.SETUP)
                .setupPhase(SetupPhase.COIN_FLIP_PENDING)
                .coinFlipChooser(chooser)
                .players(states)
                .build();

        matchStateService.persistSnapshot(matchId, state);
        publish(matchId, new CoinFlipQuestionEvent(chooser));

        timeoutScheduler.schedule(matchId, COIN_FLIP_TIMEOUT_S,
                () -> setupActionService.handleCoinFlipTimeout(matchId));
    }

    // ---- Helpers --------------------------------------------------------------

    private Map<Player, MatchPlayerEntity> loadPlayers(Long matchId) {
        Map<Player, MatchPlayerEntity> bySlot = new EnumMap<>(Player.class);
        for (MatchPlayerEntity mp : matchPlayerRepository.findByMatchId(matchId)) {
            bySlot.put(toPlayer(mp.getSlot()), mp);
        }
        if (bySlot.size() != 2) {
            throw new IllegalStateException(
                    "Setup requiere exactamente 2 jugadores para la partida " + matchId
                            + "; se encontraron " + bySlot.size() + ".");
        }
        return bySlot;
    }

    private static Player toPlayer(PlayerSlot slot) {
        return slot == PlayerSlot.ONE ? Player.ONE : Player.TWO;
    }

    private Deque<Card> buildDeck(DeckEntity deck) {
        Deque<Card> pile = new ArrayDeque<>();
        for (DeckCardEntity dc : deck.getCards()) {
            Card card = cardRegistry.from(dc.getCard());
            for (int i = 0; i < dc.getQuantity(); i++) {
                pile.add(card);
            }
        }
        return pile;
    }

    private void publish(Long matchId, MatchEvent event) {
        MatchContext.set(matchId);
        try {
            eventPublisher.publish(event);
        } finally {
            MatchContext.clear();
        }
    }
}
