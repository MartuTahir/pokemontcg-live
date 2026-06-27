package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.dtos.matches.CardDto;
import ar.edu.utn.frc.tup.piii.dtos.matches.LogEntryDto;
import ar.edu.utn.frc.tup.piii.dtos.matches.MatchStateDto;
import ar.edu.utn.frc.tup.piii.dtos.matches.SurrenderResponseDto;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.CardType;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import ar.edu.utn.frc.tup.piii.services.exceptions.CardNotInHandException;
import ar.edu.utn.frc.tup.piii.services.exceptions.InvalidTrainerCardIdException;
import ar.edu.utn.frc.tup.piii.entities.UserEntity;
import ar.edu.utn.frc.tup.piii.entities.match.MatchEndReason;
import ar.edu.utn.frc.tup.piii.entities.match.MatchEntity;
import ar.edu.utn.frc.tup.piii.entities.match.MatchLogEntity;
import ar.edu.utn.frc.tup.piii.entities.match.MatchPlayerEntity;
import ar.edu.utn.frc.tup.piii.entities.match.MatchSnapshotEntity;
import ar.edu.utn.frc.tup.piii.entities.match.MatchStatus;
import ar.edu.utn.frc.tup.piii.entities.match.PlayerSlot;
import ar.edu.utn.frc.tup.piii.mappers.MatchStateDtoMapper;
import ar.edu.utn.frc.tup.piii.match.MatchStateRegistry;
import ar.edu.utn.frc.tup.piii.match.snapshot.GameStateCodec;
import ar.edu.utn.frc.tup.piii.repositories.match.MatchLogRepository;
import ar.edu.utn.frc.tup.piii.repositories.match.MatchPlayerRepository;
import ar.edu.utn.frc.tup.piii.repositories.match.MatchRepository;
import ar.edu.utn.frc.tup.piii.repositories.match.MatchSnapshotRepository;
import ar.edu.utn.frc.tup.piii.services.MatchStateService;
import ar.edu.utn.frc.tup.piii.services.exceptions.MatchNotFoundException;
import ar.edu.utn.frc.tup.piii.services.exceptions.MatchNotInProgressException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Default {@link MatchStateService}. Snapshots are the read optimisation (the
 * in-memory {@link MatchStateRegistry} caches the live state); the persisted
 * snapshot + append-only log are the source of truth that survives a restart.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class MatchStateServiceImpl implements MatchStateService {

    private static final long FIRST_SEQ = 1L;
    private static final Set<String> DECK_MODE_TRAINER_IDS = Set.of("xy1-118", "xy1-123");
    private static final int GREAT_BALL_LOOK = 7;

    private final MatchRepository matchRepository;
    private final MatchPlayerRepository matchPlayerRepository;
    private final MatchSnapshotRepository snapshotRepository;
    private final MatchLogRepository logRepository;
    private final GameStateCodec codec;
    private final MatchStateRegistry registry;
    private final MatchStateDtoMapper stateMapper;

    @Override
    public void persistSnapshot(Long matchId, GameState state) {
        MatchEntity match = requireMatch(matchId);
        // seqInTurn (and the log seq in appendLog) are derived as MAX + 1. Safe
        // because the turn flow serializes actions per match — a single writer at
        // a time. If multi-node / concurrent action sources are ever introduced,
        // move these counters to a DB sequence or guard the match row with a lock.
        int seqInTurn = snapshotRepository
                .findTopByMatchIdAndTurnNumberOrderBySeqInTurnDesc(matchId, state.getTurnNumber())
                .map(latest -> latest.getSeqInTurn() + 1)
                .orElse(0);
        snapshotRepository.save(MatchSnapshotEntity.builder()
                .match(match)
                .turnNumber(state.getTurnNumber())
                .seqInTurn(seqInTurn)
                .payload(codec.serialize(state))
                .build());
        registry.put(matchId, state);
    }

    @Override
    public GameState reconstruct(Long matchId) {
        requireMatch(matchId);
        MatchSnapshotEntity latest = snapshotRepository
                .findTopByMatchIdOrderByTurnNumberDescSeqInTurnDesc(matchId)
                .orElseThrow(() -> new MatchNotFoundException(
                        "La partida " + matchId + " no tiene un snapshot para reconstruir."));
        GameState state = codec.deserialize(latest.getPayload());
        registry.put(matchId, state);
        return state;
    }

    @Override
    @Transactional(readOnly = true)
    public GameState getLiveState(Long matchId) {
        // Validate the match exists (404 to callers that race the registry vs
        // a fresh shutdown). Reading-only — the registry/snapshot fallback is
        // the same one getMatchState already trusts.
        requireMatch(matchId);
        return liveOrReconstructed(matchId);
    }

    @Override
    @Transactional(readOnly = true)
    public MatchStateDto getMatchState(Long matchId, Long userId) {
        MatchEntity match = requireMatch(matchId);
        List<MatchPlayerEntity> players = matchPlayerRepository.findByMatchId(matchId);
        Player perspective = perspectiveOf(players, matchId, userId);
        String yourUsername = players.stream()
                .filter(p -> toPlayer(p.getSlot()) == perspective)
                .map(p -> p.getUser().getUsername())
                .findFirst()
                .orElse("Jugador");
        String opponentUsername = players.stream()
                .filter(p -> toPlayer(p.getSlot()) != perspective)
                .map(p -> p.getUser().getUsername())
                .findFirst()
                .orElse("Rival");
        GameState state = liveOrReconstructed(matchId);
        List<LogEntryDto> log = logRepository.findByMatchIdOrderBySeqAsc(matchId).stream()
                .map(stateMapper::toLogEntryDto)
                .toList();
        return stateMapper.toMatchStateDto(
                matchId, match.getStatus(), state, perspective,
                yourUsername, opponentUsername,
                winnerSlot(players, match.getWinner()), endReasonName(match), log);
    }

    @Override
    @Transactional(readOnly = true)
    public List<LogEntryDto> getLog(Long matchId, Long userId, Integer fromTurn) {
        requireMatch(matchId);
        // The log is participant-only: resolving the perspective throws 404 for
        // anyone who is not a player of this match.
        perspectiveOf(matchPlayerRepository.findByMatchId(matchId), matchId, userId);
        return logRepository.findByMatchIdOrderBySeqAsc(matchId).stream()
                .filter(entry -> fromTurn == null || entry.getTurnNumber() >= fromTurn)
                .map(stateMapper::toLogEntryDto)
                .toList();
    }

    @Override
    public long appendLog(Long matchId, int turnNumber, String eventType, String payload) {
        MatchEntity match = requireMatch(matchId);
        long nextSeq = logRepository.findTopByMatchIdOrderBySeqDesc(matchId)
                .map(last -> last.getSeq() + 1)
                .orElse(FIRST_SEQ);
        logRepository.save(MatchLogEntity.builder()
                .match(match)
                .seq(nextSeq)
                .turnNumber(turnNumber)
                .eventType(eventType)
                .payload(payload)
                .build());
        return nextSeq;
    }

    @Override
    public SurrenderResponseDto surrender(Long matchId, Long userId) {
        MatchEntity match = requireMatch(matchId);
        if (match.getStatus() == MatchStatus.FINISHED) {
            throw new MatchNotInProgressException("La partida " + matchId + " ya terminó.");
        }

        List<MatchPlayerEntity> players = matchPlayerRepository.findByMatchId(matchId);
        MatchPlayerEntity quitter = players.stream()
                .filter(player -> player.getUser().getId().equals(userId))
                .findFirst()
                .orElseThrow(() -> new MatchNotFoundException(
                        "La partida " + matchId + " no está disponible para este usuario."));
        MatchPlayerEntity opponent = players.stream()
                .filter(player -> !player.getUser().getId().equals(userId))
                .findFirst()
                .orElseThrow(() -> new MatchNotInProgressException(
                        "No se puede abandonar una partida que todavía no tiene oponente."));

        match.setStatus(MatchStatus.FINISHED);
        match.setWinner(opponent.getUser());
        match.setEndReason(MatchEndReason.SURRENDER);
        match.setFinishedAt(LocalDateTime.now());
        matchRepository.save(match);

        int turnNumber = snapshotRepository
                .findTopByMatchIdOrderByTurnNumberDescSeqInTurnDesc(matchId)
                .map(MatchSnapshotEntity::getTurnNumber)
                .orElse(0);
        appendLog(matchId, turnNumber, "SURRENDER",
                "{\"surrenderedBy\":" + slotNumber(quitter.getSlot()) + "}");

        return SurrenderResponseDto.builder()
                .matchId(matchId)
                .state(MatchStatus.FINISHED.name())
                .winner(slotNumber(opponent.getSlot()))
                .endReason(MatchEndReason.SURRENDER.name())
                .build();
    }

    private MatchEntity requireMatch(Long matchId) {
        return matchRepository.findById(matchId)
                .orElseThrow(() -> new MatchNotFoundException(
                        "Partida " + matchId + " no encontrada."));
    }

    /**
     * Live state from memory, or rehydrated from the latest snapshot (which also
     * repopulates the cache), or {@code null} when the match has no snapshot yet.
     */
    private GameState liveOrReconstructed(Long matchId) {
        return registry.find(matchId)
                .or(() -> snapshotRepository
                        .findTopByMatchIdOrderByTurnNumberDescSeqInTurnDesc(matchId)
                        .map(snapshot -> {
                            GameState state = codec.deserialize(snapshot.getPayload());
                            registry.put(matchId, state);
                            return state;
                        }))
                .orElse(null);
    }

    private Player perspectiveOf(List<MatchPlayerEntity> players, Long matchId, Long userId) {
        return players.stream()
                .filter(player -> player.getUser().getId().equals(userId))
                .map(player -> toPlayer(player.getSlot()))
                .findFirst()
                .orElseThrow(() -> new MatchNotFoundException(
                        "La partida " + matchId + " no está disponible para este usuario."));
    }

    private Object winnerSlot(List<MatchPlayerEntity> players, UserEntity winner) {
        if (winner == null) {
            return null;
        }
        return players.stream()
                .filter(player -> player.getUser().getId().equals(winner.getId()))
                .map(player -> (Object) Integer.valueOf(slotNumber(player.getSlot())))
                .findFirst()
                .orElse(null);
    }

    /** Persisted end reason as its enum name, or {@code null} while the match runs. */
    private String endReasonName(MatchEntity match) {
        return match.getEndReason() == null ? null : match.getEndReason().name();
    }

    private Player toPlayer(PlayerSlot slot) {
        return slot == PlayerSlot.ONE ? Player.ONE : Player.TWO;
    }

    private int slotNumber(PlayerSlot slot) {
        return slot == PlayerSlot.ONE ? 1 : 2;
    }

    @Override
    @Transactional(readOnly = true)
    public List<CardDto> getEligibleDeckCards(Long matchId, Long userId, String trainerCardId) {
        if (!DECK_MODE_TRAINER_IDS.contains(trainerCardId)) {
            throw new InvalidTrainerCardIdException(
                    "La carta '" + trainerCardId + "' no es una carta de selección de mazo.");
        }

        List<MatchPlayerEntity> players = matchPlayerRepository.findByMatchId(matchId);
        Player perspective = perspectiveOf(players, matchId, userId);

        GameState state = liveOrReconstructed(matchId);
        if (state == null) {
            throw new ar.edu.utn.frc.tup.piii.services.exceptions.MatchNotInProgressException(
                    "La partida " + matchId + " no tiene un estado activo.");
        }

        PlayerState playerState = state.getPlayers().get(perspective);
        boolean hasCardInHand = playerState.getHand().stream()
                .anyMatch(c -> trainerCardId.equals(c.getId()));
        if (!hasCardInHand) {
            throw new CardNotInHandException(
                    "La carta '" + trainerCardId + "' no está en tu mano.");
        }

        List<Card> eligible = switch (trainerCardId) {
            case "xy1-118" -> eligibleForGreatBall(playerState.getDeckPile());
            case "xy1-123" -> eligibleForProfessorsLetter(playerState.getDeckPile());
            default -> List.of();
        };

        return eligible.stream().map(stateMapper::toCardDto).toList();
    }

    private List<Card> eligibleForGreatBall(Deque<Card> deck) {
        List<Card> result = new ArrayList<>();
        int count = 0;
        for (Card card : deck) {
            if (count >= GREAT_BALL_LOOK) break;
            if (isPokemon(card.getType())) result.add(card);
            count++;
        }
        return result;
    }

    private List<Card> eligibleForProfessorsLetter(Deque<Card> deck) {
        return deck.stream()
                .filter(c -> c.getType() == CardType.ENERGIA_BASICA)
                .toList();
    }

    private static boolean isPokemon(CardType type) {
        return type == CardType.POKEMON_BASICO
                || type == CardType.POKEMON_FASE_1
                || type == CardType.POKEMON_FASE_2
                || type == CardType.POKEMON_EX
                || type == CardType.MEGA_EX;
    }
}
