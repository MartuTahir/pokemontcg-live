package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.dtos.matches.ws.ErrorCode;
import ar.edu.utn.frc.tup.piii.dtos.matches.ws.PlayerActionMessage;
import ar.edu.utn.frc.tup.piii.engine.GameEngine;
import ar.edu.utn.frc.tup.piii.engine.effect.DeckShuffler;
import ar.edu.utn.frc.tup.piii.engine.event.ChooseStarterQuestionEvent;
import ar.edu.utn.frc.tup.piii.engine.event.CoinFlipResolvedEvent;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEvent;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.event.MatchSetupCompletedEvent;
import ar.edu.utn.frc.tup.piii.engine.event.MulliganBonusDrawnEvent;
import ar.edu.utn.frc.tup.piii.engine.event.MulliganDeclaredEvent;
import ar.edu.utn.frc.tup.piii.engine.event.SetupPlacementStartEvent;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.CardType;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.MatchState;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import ar.edu.utn.frc.tup.piii.engine.model.state.SetupPhase;
import ar.edu.utn.frc.tup.piii.engine.status.CoinFlipper;
import ar.edu.utn.frc.tup.piii.entities.match.MatchEntity;
import ar.edu.utn.frc.tup.piii.entities.match.MatchPlayerEntity;
import ar.edu.utn.frc.tup.piii.entities.match.MatchStatus;
import ar.edu.utn.frc.tup.piii.entities.match.PlayerSlot;
import ar.edu.utn.frc.tup.piii.match.MatchContext;
import ar.edu.utn.frc.tup.piii.repositories.match.MatchPlayerRepository;
import ar.edu.utn.frc.tup.piii.repositories.match.MatchRepository;
import ar.edu.utn.frc.tup.piii.services.ActionExecutionResult;
import ar.edu.utn.frc.tup.piii.services.MatchSetupActionService;
import ar.edu.utn.frc.tup.piii.services.MatchStateNotifier;
import ar.edu.utn.frc.tup.piii.services.MatchStateService;
import ar.edu.utn.frc.tup.piii.services.SetupTimeoutScheduler;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Handles the interactive RF-01a setup steps (#349):
 * CHOOSE_SIDE → CHOOSE_STARTER → PLACE_ACTIVE_SETUP / PLACE_BENCH_SETUP.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class MatchSetupActionServiceImpl implements MatchSetupActionService {

    static final int INITIAL_HAND_SIZE = 7;
    static final int PRIZE_COUNT = 6;
    static final int BENCH_MAX = 5;
    static final long COIN_FLIP_TIMEOUT_S = 15L;
    static final long PLACEMENT_TIMEOUT_S = 30L;

    private final MatchRepository matchRepository;
    private final MatchPlayerRepository matchPlayerRepository;
    private final MatchStateService matchStateService;
    private final MatchStateNotifier stateNotifier;
    private final MatchEventPublisher eventPublisher;
    private final CoinFlipper coinFlipper;
    private final DeckShuffler deckShuffler;
    private final SetupTimeoutScheduler timeoutScheduler;
    private final GameEngine gameEngine;

    @Override
    public ActionExecutionResult handle(Long matchId, Long userId, PlayerActionMessage message) {
        Optional<MatchEntity> maybeMatch = matchRepository.findById(matchId);
        if (maybeMatch.isEmpty()) {
            return reject(ErrorCode.MATCH_NOT_FOUND,
                    "La partida " + matchId + " no existe.", message.typeName());
        }
        if (maybeMatch.get().getStatus() != MatchStatus.SETUP) {
            return reject(ErrorCode.MATCH_NOT_ACTIVE,
                    "La partida no está en fase de preparación.", message.typeName());
        }

        GameState state = matchStateService.getLiveState(matchId);
        if (state == null) {
            return reject(ErrorCode.MATCH_NOT_ACTIVE,
                    "La partida no tiene estado de juego inicializado.", message.typeName());
        }

        List<MatchPlayerEntity> players = matchPlayerRepository.findByMatchId(matchId);
        Optional<Player> actor = participantOf(players, userId);
        if (actor.isEmpty()) {
            return reject(ErrorCode.NOT_PARTICIPANT,
                    "No sos jugador de la partida " + matchId + ".", message.typeName());
        }

        return switch (message) {
            case PlayerActionMessage.ChooseSide m ->
                    handleChooseSide(matchId, actor.get(), m, state);
            case PlayerActionMessage.ChooseStarter m ->
                    handleChooseStarter(matchId, actor.get(), m, state, maybeMatch.get());
            case PlayerActionMessage.PlaceActiveSetup m ->
                    handlePlaceActive(matchId, actor.get(), m, state);
            case PlayerActionMessage.PlaceBenchSetup m ->
                    handlePlaceBench(matchId, actor.get(), m, state);
            case PlayerActionMessage.ConfirmPlacement m ->
                    handleConfirmPlacement(matchId, actor.get(), m, state, maybeMatch.get());
            case PlayerActionMessage.MulliganBonus m ->
                    handleMulliganBonus(matchId, actor.get(), m, state);
            default -> reject(ErrorCode.MALFORMED_PAYLOAD,
                    "Acción '" + message.typeName() + "' no válida durante el setup.", message.typeName());
        };
    }

    // ---- CHOOSE_SIDE ----------------------------------------------------------

    private ActionExecutionResult handleChooseSide(Long matchId, Player actor,
            PlayerActionMessage.ChooseSide msg, GameState state) {
        if (state.getSetupPhase() != SetupPhase.COIN_FLIP_PENDING) {
            return reject(ErrorCode.RULE_VIOLATION,
                    "No es el momento de elegir cara o cruz.", msg.typeName());
        }
        if (actor != state.getCoinFlipChooser()) {
            return reject(ErrorCode.RULE_VIOLATION,
                    "No te corresponde elegir cara o cruz.", msg.typeName());
        }
        String side = msg.side();
        if (!"HEADS".equalsIgnoreCase(side) && !"TAILS".equalsIgnoreCase(side)) {
            return reject(ErrorCode.MALFORMED_PAYLOAD,
                    "side debe ser HEADS o TAILS.", msg.typeName());
        }

        timeoutScheduler.cancel(matchId);

        boolean coinLandsHeads = coinFlipper.flip();
        boolean playerChoseHeads = "HEADS".equalsIgnoreCase(side);
        Player winner = (coinLandsHeads == playerChoseHeads) ? actor : actor.opponent();
        Player resolvedStarter = coinLandsHeads ? Player.ONE : Player.TWO;

        state.setCoinFlipWinner(winner);
        state.setSetupPhase(SetupPhase.CHOOSE_STARTER_PENDING);

        publish(matchId, new CoinFlipResolvedEvent(resolvedStarter, coinLandsHeads ? "HEADS" : "TAILS"));
        publish(matchId, new ChooseStarterQuestionEvent(winner));
        matchStateService.persistSnapshot(matchId, state);
        stateNotifier.broadcastState(matchId);

        timeoutScheduler.schedule(matchId, COIN_FLIP_TIMEOUT_S,
                () -> autoChooseStarter(matchId));
        return new ActionExecutionResult.Accepted();
    }

    // ---- CHOOSE_STARTER -------------------------------------------------------

    private ActionExecutionResult handleChooseStarter(Long matchId, Player actor,
            PlayerActionMessage.ChooseStarter msg, GameState state, MatchEntity match) {
        if (state.getSetupPhase() != SetupPhase.CHOOSE_STARTER_PENDING) {
            return reject(ErrorCode.RULE_VIOLATION,
                    "No es el momento de elegir quién comienza.", msg.typeName());
        }
        if (actor != state.getCoinFlipWinner()) {
            return reject(ErrorCode.RULE_VIOLATION,
                    "No te corresponde elegir quién comienza.", msg.typeName());
        }
        String choice = msg.choice();
        if (!"SELF".equalsIgnoreCase(choice) && !"OPPONENT".equalsIgnoreCase(choice)) {
            return reject(ErrorCode.MALFORMED_PAYLOAD,
                    "choice debe ser SELF u OPPONENT.", msg.typeName());
        }

        timeoutScheduler.cancel(matchId);
        Player startingPlayer = "SELF".equalsIgnoreCase(choice) ? actor : actor.opponent();
        dealAndStartPlacement(matchId, state, startingPlayer);
        return new ActionExecutionResult.Accepted();
    }

    // ---- PLACE_ACTIVE_SETUP ---------------------------------------------------

    private ActionExecutionResult handlePlaceActive(Long matchId, Player actor,
            PlayerActionMessage.PlaceActiveSetup msg, GameState state) {
        if (state.getSetupPhase() != SetupPhase.PLACEMENT_PENDING) {
            return reject(ErrorCode.RULE_VIOLATION,
                    "No es el momento de colocar el Pokémon Activo.", msg.typeName());
        }
        PlayerState ps = state.getPlayers().get(actor);
        if (ps.getActivePokemon() != null) {
            return reject(ErrorCode.RULE_VIOLATION,
                    "Ya tenés un Pokémon Activo colocado.", msg.typeName());
        }
        Optional<Card> card = findBasicInHand(ps, msg.cardId());
        if (card.isEmpty()) {
            return reject(ErrorCode.RULE_VIOLATION,
                    "La carta '" + msg.cardId() + "' no está en tu mano o no es un Pokémon Básico.",
                    msg.typeName());
        }

        ps.getHand().remove(card.get());
        ps.setActivePokemon(CardInPlay.builder().card(card.get()).build());
        matchStateService.persistSnapshot(matchId, state);
        stateNotifier.broadcastState(matchId);
        return new ActionExecutionResult.Accepted();
    }

    // ---- CONFIRM_PLACEMENT ----------------------------------------------------

    private ActionExecutionResult handleConfirmPlacement(Long matchId, Player actor,
            PlayerActionMessage.ConfirmPlacement msg, GameState state, MatchEntity match) {
        if (state.getSetupPhase() != SetupPhase.PLACEMENT_PENDING) {
            return reject(ErrorCode.RULE_VIOLATION,
                    "No es el momento de confirmar la colocación.", msg.typeName());
        }
        PlayerState ps = state.getPlayers().get(actor);
        if (ps.getActivePokemon() == null) {
            return reject(ErrorCode.RULE_VIOLATION,
                    "Debés colocar un Pokémon Activo antes de confirmar.", msg.typeName());
        }
        if (ps.isSetupConfirmed()) {
            return new ActionExecutionResult.Accepted();
        }
        ps.setSetupConfirmed(true);
        if (bothPlayersConfirmed(state)) {
            timeoutScheduler.cancel(matchId);
            activateMatch(matchId, state, match);
        } else {
            matchStateService.persistSnapshot(matchId, state);
            stateNotifier.broadcastState(matchId);
        }
        return new ActionExecutionResult.Accepted();
    }

    // ---- PLACE_BENCH_SETUP ----------------------------------------------------

    private ActionExecutionResult handlePlaceBench(Long matchId, Player actor,
            PlayerActionMessage.PlaceBenchSetup msg, GameState state) {
        if (state.getSetupPhase() != SetupPhase.PLACEMENT_PENDING) {
            return reject(ErrorCode.RULE_VIOLATION,
                    "No es el momento de colocar Pokémon en Banca.", msg.typeName());
        }
        PlayerState ps = state.getPlayers().get(actor);
        int idx = msg.benchIndex();
        if (idx < 0 || idx >= BENCH_MAX) {
            return reject(ErrorCode.MALFORMED_PAYLOAD,
                    "benchIndex debe estar entre 0 y " + (BENCH_MAX - 1) + ".", msg.typeName());
        }
        long occupied = ps.getBench().stream().filter(Objects::nonNull).count();
        if (occupied >= BENCH_MAX) {
            return reject(ErrorCode.RULE_VIOLATION,
                    "La Banca ya está llena.", msg.typeName());
        }
        CardInPlay existing = idx < ps.getBench().size() ? ps.getBench().get(idx) : null;
        if (existing != null) {
            return reject(ErrorCode.RULE_VIOLATION,
                    "El slot " + idx + " de la Banca ya está ocupado.", msg.typeName());
        }
        Optional<Card> card = findBasicInHand(ps, msg.cardId());
        if (card.isEmpty()) {
            return reject(ErrorCode.RULE_VIOLATION,
                    "La carta '" + msg.cardId() + "' no está en tu mano o no es un Pokémon Básico.",
                    msg.typeName());
        }

        ps.getHand().remove(card.get());
        List<CardInPlay> bench = ps.getBench();
        while (bench.size() <= idx) {
            bench.add(null);
        }
        bench.set(idx, CardInPlay.builder().card(card.get()).build());
        matchStateService.persistSnapshot(matchId, state);
        stateNotifier.broadcastState(matchId);
        return new ActionExecutionResult.Accepted();
    }

    // ---- Dealing + mulligan ---------------------------------------------------

    /**
     * Deals hands (with mulligan loop), prizes, transitions to PLACEMENT_PENDING
     * and schedules the placement timeout.
     */
    void dealAndStartPlacement(Long matchId, GameState state, Player startingPlayer) {
        state.setStartingPlayer(startingPlayer);
        state.setCurrentPlayer(startingPlayer);

        Map<Player, Integer> mulligans = new EnumMap<>(Player.class);
        for (Player p : Player.values()) {
            mulligans.put(p, dealOpeningHand(matchId, p, state.getPlayers().get(p)));
        }
        state.setSetupMulligans(mulligans);
        state.setSetupMulliganBonusChoices(new EnumMap<>(Player.class));
        if (hasAnyMulligan(mulligans)) {
            state.setSetupPhase(SetupPhase.MULLIGAN_BONUS_PENDING);
            matchStateService.persistSnapshot(matchId, state);
            stateNotifier.broadcastState(matchId);
            return;
        }

        startPlacement(matchId, state);
    }

    private ActionExecutionResult handleMulliganBonus(Long matchId, Player actor,
            PlayerActionMessage.MulliganBonus msg, GameState state) {
        if (state.getSetupPhase() != SetupPhase.MULLIGAN_BONUS_PENDING) {
            return reject(ErrorCode.RULE_VIOLATION,
                    "No es el momento de elegir cartas bonus por mulligan.", msg.typeName());
        }

        int available = state.getSetupMulligans().getOrDefault(actor.opponent(), 0);
        if (available <= 0) {
            return reject(ErrorCode.RULE_VIOLATION,
                    "No tenés cartas bonus disponibles por mulligan.", msg.typeName());
        }
        if (state.getSetupMulliganBonusChoices().containsKey(actor)) {
            return new ActionExecutionResult.Accepted();
        }
        if (msg.cardsToDraw() < 0 || msg.cardsToDraw() > available) {
            return reject(ErrorCode.MALFORMED_PAYLOAD,
                    "cardsToDraw debe estar entre 0 y " + available + ".", msg.typeName());
        }

        state.getSetupMulliganBonusChoices().put(actor, msg.cardsToDraw());
        if (allMulliganBonusChoicesReceived(state)) {
            applyMulliganBonusChoices(matchId, state);
            startPlacement(matchId, state);
        } else {
            matchStateService.persistSnapshot(matchId, state);
            stateNotifier.broadcastState(matchId);
        }
        return new ActionExecutionResult.Accepted();
    }

    private void applyMulliganBonusChoices(Long matchId, GameState state) {
        for (Player p : Player.values()) {
            if (state.getSetupMulligans().getOrDefault(p.opponent(), 0) <= 0) {
                continue;
            }
            int cardsToDraw = state.getSetupMulliganBonusChoices().getOrDefault(p, 0);
            drawN(state.getPlayers().get(p), cardsToDraw);
            publish(matchId, new MulliganBonusDrawnEvent(p, cardsToDraw));
        }
    }

    private void startPlacement(Long matchId, GameState state) {
        for (Player p : Player.values()) {
            dealPrizes(state.getPlayers().get(p));
        }
        state.setSetupPhase(SetupPhase.PLACEMENT_PENDING);
        publish(matchId, new SetupPlacementStartEvent());
        matchStateService.persistSnapshot(matchId, state);
        stateNotifier.broadcastState(matchId);

        timeoutScheduler.schedule(matchId, PLACEMENT_TIMEOUT_S,
                () -> autoPlaceActive(matchId));
    }

    private int dealOpeningHand(Long matchId, Player player, PlayerState ps) {
        if (!hasSetupBasic(ps.getDeckPile())) {
            throw new IllegalStateException(
                    "El mazo de " + player + " no contiene Pok\u00e9mon B\u00e1sico ni Pok\u00e9mon-EX.");
        }
        drawN(ps, INITIAL_HAND_SIZE);
        int mulligans = 0;
        while (!hasBasic(ps.getHand())) {
            publish(matchId, new MulliganDeclaredEvent(player, cardIds(ps.getHand())));
            ps.getDeckPile().addAll(ps.getHand());
            ps.getHand().clear();
            deckShuffler.shuffle(ps.getDeckPile());
            drawN(ps, INITIAL_HAND_SIZE);
            mulligans++;
        }
        return mulligans;
    }

    private static void dealPrizes(PlayerState ps) {
        for (int i = 0; i < PRIZE_COUNT && !ps.getDeckPile().isEmpty(); i++) {
            ps.getPrizeCards().add(ps.getDeckPile().poll());
        }
    }

    // ---- Match activation ------------------------------------------------------

    @Transactional
    void activateMatch(Long matchId, GameState state, MatchEntity match) {
        state.setMatchState(MatchState.ACTIVE);
        state.setSetupPhase(null);
        state.setCoinFlipChooser(null);
        state.setCoinFlipWinner(null);
        state.setTurnNumber(1);

        publish(matchId, new MatchSetupCompletedEvent(state.getStartingPlayer()));
        gameEngine.startTurn(state);
        matchStateService.persistSnapshot(matchId, state);

        match.setStatus(MatchStatus.ACTIVE);
        matchRepository.save(match);
        stateNotifier.broadcastState(matchId);
        log.info("Match {} activated — starting player: {}", matchId, state.getStartingPlayer());
    }

    // ---- Timeout fallbacks ----------------------------------------------------

    @Override
    public void handleCoinFlipTimeout(Long matchId) {
        GameState state = matchStateService.getLiveState(matchId);
        if (state == null || state.getSetupPhase() != SetupPhase.COIN_FLIP_PENDING) {
            return;
        }
        boolean coinLandsHeads = coinFlipper.flip();
        Player chooser = state.getCoinFlipChooser();
        Player winner = coinLandsHeads ? chooser : chooser.opponent();
        Player resolvedStarter = coinLandsHeads ? Player.ONE : Player.TWO;

        state.setCoinFlipWinner(winner);
        state.setSetupPhase(SetupPhase.CHOOSE_STARTER_PENDING);

        publish(matchId, new CoinFlipResolvedEvent(resolvedStarter, coinLandsHeads ? "HEADS" : "TAILS"));
        publish(matchId, new ChooseStarterQuestionEvent(winner));
        matchStateService.persistSnapshot(matchId, state);
        stateNotifier.broadcastState(matchId);

        timeoutScheduler.schedule(matchId, COIN_FLIP_TIMEOUT_S,
                () -> autoChooseStarter(matchId));
        log.info("Match {} coin-flip timeout — winner: {}", matchId, winner);
    }

    void autoChooseStarter(Long matchId) {
        GameState state = matchStateService.getLiveState(matchId);
        if (state == null || state.getSetupPhase() != SetupPhase.CHOOSE_STARTER_PENDING) {
            return;
        }
        Player randomStarter = coinFlipper.flip() ? Player.ONE : Player.TWO;
        log.info("Match {} choose-starter timeout — auto-selecting {}", matchId, randomStarter);
        dealAndStartPlacement(matchId, state, randomStarter);
    }

    void autoPlaceActive(Long matchId) {
        GameState state = matchStateService.getLiveState(matchId);
        if (state == null || state.getSetupPhase() != SetupPhase.PLACEMENT_PENDING) {
            return;
        }
        Optional<MatchEntity> match = matchRepository.findById(matchId);
        if (match.isEmpty()) {
            return;
        }
        log.info("Match {} placement timeout — auto-placing basics", matchId);
        for (Player p : Player.values()) {
            PlayerState ps = state.getPlayers().get(p);
            if (ps.getActivePokemon() == null) {
                int idx = firstBasicIndex(ps.getHand());
                if (idx >= 0) {
                    Card card = ps.getHand().remove(idx);
                    ps.setActivePokemon(CardInPlay.builder().card(card).build());
                }
            }
        }
        activateMatch(matchId, state, match.get());
    }

    // ---- Helpers --------------------------------------------------------------

    private static boolean bothPlayersHaveActive(GameState state) {
        return state.getPlayers().values().stream()
                .allMatch(ps -> ps.getActivePokemon() != null);
    }

    private static boolean bothPlayersConfirmed(GameState state) {
        return state.getPlayers().values().stream()
                .allMatch(PlayerState::isSetupConfirmed);
    }

    private static boolean hasAnyMulligan(Map<Player, Integer> mulligans) {
        return mulligans.values().stream().anyMatch(count -> count > 0);
    }

    private static boolean allMulliganBonusChoicesReceived(GameState state) {
        for (Player p : Player.values()) {
            if (state.getSetupMulligans().getOrDefault(p.opponent(), 0) > 0
                    && !state.getSetupMulliganBonusChoices().containsKey(p)) {
                return false;
            }
        }
        return true;
    }

    private static Optional<Card> findBasicInHand(PlayerState ps, String cardId) {
        return ps.getHand().stream()
                .filter(c -> c.getId().equals(cardId) && isBasic(c))
                .findFirst();
    }

    private static boolean isBasic(Card card) {
        return card.getType() == CardType.POKEMON_BASICO
                || card.getType() == CardType.POKEMON_EX;
    }

    private static boolean hasBasic(List<Card> hand) {
        return firstBasicIndex(hand) >= 0;
    }

    private static boolean hasSetupBasic(Iterable<Card> cards) {
        for (Card card : cards) {
            if (isBasic(card)) return true;
        }
        return false;
    }

    private static int firstBasicIndex(List<Card> hand) {
        for (int i = 0; i < hand.size(); i++) {
            if (isBasic(hand.get(i))) return i;
        }
        return -1;
    }

    private static void drawN(PlayerState ps, int n) {
        for (int i = 0; i < n && !ps.getDeckPile().isEmpty(); i++) {
            ps.getHand().add(ps.getDeckPile().poll());
        }
    }

    private static List<String> cardIds(List<Card> cards) {
        return cards.stream().map(Card::getId).toList();
    }

    private void publish(Long matchId, MatchEvent event) {
        MatchContext.set(matchId);
        try {
            eventPublisher.publish(event);
        } finally {
            MatchContext.clear();
        }
    }

    private static ActionExecutionResult reject(ErrorCode code, String reason, String actionType) {
        return new ActionExecutionResult.Rejected(code, reason, actionType);
    }

    private static Optional<Player> participantOf(List<MatchPlayerEntity> players, Long userId) {
        return players.stream()
                .filter(p -> p.getUser() != null && userId.equals(p.getUser().getId()))
                .map(p -> p.getSlot() == PlayerSlot.ONE ? Player.ONE : Player.TWO)
                .findFirst();
    }
}
