package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.engine.effect.DeckShuffler;
import ar.edu.utn.frc.tup.piii.engine.event.CoinFlipResolvedEvent;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEvent;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.event.MatchSetupCompletedEvent;
import ar.edu.utn.frc.tup.piii.engine.event.MulliganDeclaredEvent;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.CardType;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.MatchState;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import ar.edu.utn.frc.tup.piii.engine.model.state.TurnPhase;
import ar.edu.utn.frc.tup.piii.engine.status.CoinFlipper;
import ar.edu.utn.frc.tup.piii.entities.DeckCardEntity;
import ar.edu.utn.frc.tup.piii.entities.DeckEntity;
import ar.edu.utn.frc.tup.piii.entities.match.MatchPlayerEntity;
import ar.edu.utn.frc.tup.piii.entities.match.PlayerSlot;
import ar.edu.utn.frc.tup.piii.match.CardRegistry;
import ar.edu.utn.frc.tup.piii.match.MatchContext;
import ar.edu.utn.frc.tup.piii.repositories.match.MatchPlayerRepository;
import ar.edu.utn.frc.tup.piii.services.MatchSetupService;
import ar.edu.utn.frc.tup.piii.services.MatchStateService;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * RF-01a match setup (#303). See {@link MatchSetupService}.
 *
 * <p>State is built with engine model objects and handed to
 * {@link MatchStateService#persistSnapshot} (which also caches the live state),
 * so the post-setup snapshot is durable and the match is ready for turn 1. The
 * setup events are published last, with the match bound via {@link MatchContext}
 * so the persistence listener (#221) and the WS broadcaster (#218) pick them up.</p>
 */
@Service
@RequiredArgsConstructor
public class MatchSetupServiceImpl implements MatchSetupService {

    private static final int INITIAL_HAND_SIZE = 7;
    private static final int PRIZE_COUNT = 6;
    private static final int BENCH_MAX = 5;

    private final MatchPlayerRepository matchPlayerRepository;
    private final CardRegistry cardRegistry;
    private final MatchStateService matchStateService;
    private final MatchEventPublisher eventPublisher;
    private final DeckShuffler deckShuffler;
    private final CoinFlipper coinFlipper;

    @Override
    public void run(Long matchId) {
        Map<Player, MatchPlayerEntity> players = loadPlayers(matchId);

        Map<Player, PlayerState> states = new EnumMap<>(Player.class);
        Map<Player, Integer> mulligans = new EnumMap<>(Player.class);
        List<MatchEvent> events = new ArrayList<>();

        // 1) Build + shuffle each deck, then deal the opening hand with mulligans.
        for (Player player : Player.values()) {
            PlayerState ps = PlayerState.builder()
                    .deckPile(buildDeck(players.get(player).getDeck()))
                    .build();
            deckShuffler.shuffle(ps.getDeckPile());
            mulligans.put(player, dealOpeningHand(player, ps, events));
            states.put(player, ps);
        }

        // 2) Opponent bonus: for each mulligan a player declared, the opponent
        //    draws 1 extra card (RF-01a).
        for (Player player : Player.values()) {
            drawN(states.get(player), mulligans.get(player.opponent()));
        }

        // 3) Auto-placement (option B) + 6 prizes for both players.
        for (Player player : Player.values()) {
            placeAutomatically(states.get(player));
            dealPrizes(states.get(player));
        }

        // 4) Coin flip for the starting player (heads = player ONE).
        Player startingPlayer = coinFlipper.flip() ? Player.ONE : Player.TWO;
        events.add(new CoinFlipResolvedEvent(startingPlayer));
        events.add(new MatchSetupCompletedEvent(startingPlayer));

        // 5) Assemble the ACTIVE state on turn 1 (DRAW) and persist it (this also
        //    caches it as the live state).
        GameState state = GameState.builder()
                .matchState(MatchState.ACTIVE)
                .currentPlayer(startingPlayer)
                .startingPlayer(startingPlayer)
                .turnNumber(1)
                .currentPhase(TurnPhase.DRAW)
                .players(states)
                .build();
        matchStateService.persistSnapshot(matchId, state);

        // 6) Publish the setup events; persistence (#221) + broadcast (#218) react.
        publishAll(matchId, events);
    }

    // --- Players / deck ------------------------------------------------------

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

    /** Expands a deck into a draw pile, one Card instance per copy (Flyweight). */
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

    // --- Opening hand + mulligan loop ---------------------------------------

    /**
     * Draws the opening hand; while it has no Basic Pokémon, reveals it, shuffles
     * it back and redraws (RF-01a). Termination is guaranteed: a valid deck (RF-04)
     * always has at least one Basic. Returns the number of mulligans declared.
     */
    private int dealOpeningHand(Player player, PlayerState ps, List<MatchEvent> events) {
        drawN(ps, INITIAL_HAND_SIZE);
        int mulligans = 0;
        while (!hasBasic(ps.getHand())) {
            events.add(new MulliganDeclaredEvent(player, cardIds(ps.getHand())));
            ps.getDeckPile().addAll(ps.getHand());
            ps.getHand().clear();
            deckShuffler.shuffle(ps.getDeckPile());
            drawN(ps, INITIAL_HAND_SIZE);
            mulligans++;
        }
        return mulligans;
    }

    private static void drawN(PlayerState ps, int n) {
        for (int i = 0; i < n && !ps.getDeckPile().isEmpty(); i++) {
            ps.getHand().add(ps.getDeckPile().poll());
        }
    }

    // --- Placement (option B: automatic) + prizes ---------------------------

    /** First Basic in hand becomes the Active; the next Basics fill the Bench (≤5). */
    private void placeAutomatically(PlayerState ps) {
        List<Card> hand = ps.getHand();
        ps.setActivePokemon(toInPlay(hand.remove(firstBasicIndex(hand))));
        int benchIdx;
        while (ps.getBench().size() < BENCH_MAX && (benchIdx = firstBasicIndex(hand)) >= 0) {
            ps.getBench().add(toInPlay(hand.remove(benchIdx)));
        }
    }

    private void dealPrizes(PlayerState ps) {
        for (int i = 0; i < PRIZE_COUNT && !ps.getDeckPile().isEmpty(); i++) {
            ps.getPrizeCards().add(ps.getDeckPile().poll());
        }
    }

    // --- Events --------------------------------------------------------------

    private void publishAll(Long matchId, List<MatchEvent> events) {
        MatchContext.set(matchId);
        try {
            for (MatchEvent event : events) {
                eventPublisher.publish(event);
            }
        } finally {
            MatchContext.clear();
        }
    }

    // --- Card helpers --------------------------------------------------------

    private static int firstBasicIndex(List<Card> hand) {
        for (int i = 0; i < hand.size(); i++) {
            if (isBasic(hand.get(i))) {
                return i;
            }
        }
        return -1;
    }

    private static boolean hasBasic(List<Card> hand) {
        return firstBasicIndex(hand) >= 0;
    }

    private static boolean isBasic(Card card) {
        return card.getType() == CardType.POKEMON_BASICO;
    }

    private static CardInPlay toInPlay(Card card) {
        return CardInPlay.builder().card(card).build();
    }

    private static List<String> cardIds(List<Card> cards) {
        return cards.stream().map(Card::getId).toList();
    }
}
