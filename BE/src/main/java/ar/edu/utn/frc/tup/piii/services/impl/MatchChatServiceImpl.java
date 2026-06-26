package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.dtos.matches.MatchStateDto;
import ar.edu.utn.frc.tup.piii.dtos.matches.ws.ErrorCode;
import ar.edu.utn.frc.tup.piii.dtos.matches.ws.MatchChatMessageDto;
import ar.edu.utn.frc.tup.piii.dtos.matches.ws.MatchChatMessageRequest;
import ar.edu.utn.frc.tup.piii.entities.match.MatchEntity;
import ar.edu.utn.frc.tup.piii.entities.match.MatchStatus;
import ar.edu.utn.frc.tup.piii.repositories.match.MatchRepository;
import ar.edu.utn.frc.tup.piii.services.MatchChatService;
import ar.edu.utn.frc.tup.piii.services.MatchStateService;
import ar.edu.utn.frc.tup.piii.services.exceptions.MatchNotFoundException;
import ar.edu.utn.frc.tup.piii.services.exceptions.MatchNotInProgressException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Default in-memory match chat: it is bounded, participant-only and only live
 * while the match remains active.
 */
@Service
public class MatchChatServiceImpl implements MatchChatService {

    static final int MAX_MESSAGE_LENGTH = 280;
    static final int MAX_HISTORY_SIZE = 50;
    private static final String CHAT_ACTION_TYPE = "CHAT_MESSAGE";

    private final MatchRepository matchRepository;
    private final MatchStateService matchStateService;
    private final Map<Long, List<MatchChatMessageDto>> historyByMatch = new ConcurrentHashMap<>();
    private final Map<Long, AtomicLong> sequenceByMatch = new ConcurrentHashMap<>();

    public MatchChatServiceImpl(MatchRepository matchRepository, MatchStateService matchStateService) {
        this.matchRepository = matchRepository;
        this.matchStateService = matchStateService;
    }

    @Override
    @Transactional(readOnly = true)
    public List<MatchChatMessageDto> getHistory(Long matchId, Long userId) {
        requireActiveParticipant(matchId, userId);
        List<MatchChatMessageDto> history = historyByMatch.get(matchId);
        if (history == null) {
            return List.of();
        }
        synchronized (history) {
            return List.copyOf(history);
        }
    }

    @Override
    public MatchChatResult send(Long matchId, Long userId, MatchChatMessageRequest request) {
        MatchStateDto state = requireActiveParticipant(matchId, userId);
        String text = request == null ? null : request.text();
        if (text == null || text.isBlank()) {
            return reject(ErrorCode.CHAT_EMPTY_MESSAGE, "El mensaje no puede estar vacío.");
        }
        String normalized = text.trim();
        if (normalized.length() > MAX_MESSAGE_LENGTH) {
            return reject(
                    ErrorCode.CHAT_MESSAGE_TOO_LONG,
                    "El mensaje no puede superar " + MAX_MESSAGE_LENGTH + " caracteres.");
        }

        MatchChatMessageDto message = new MatchChatMessageDto(
                nextSequence(matchId),
                matchId,
                userId,
                state.getYourUsername(),
                normalized,
                Instant.now());
        append(matchId, message);
        return new MatchChatResult.Accepted(message);
    }

    private MatchStateDto requireActiveParticipant(Long matchId, Long userId) {
        MatchEntity match = matchRepository.findById(matchId)
                .orElseThrow(() -> new MatchNotFoundException("La partida " + matchId + " no existe."));
        if (match.getStatus() != MatchStatus.ACTIVE) {
            throw new MatchNotInProgressException(
                    "La partida " + matchId + " no está en curso (estado actual: " + match.getStatus() + ").");
        }
        return matchStateService.getMatchState(matchId, userId);
    }

    private MatchChatResult.Rejected reject(ErrorCode code, String reason) {
        return new MatchChatResult.Rejected(code, reason, CHAT_ACTION_TYPE);
    }

    private long nextSequence(Long matchId) {
        return sequenceByMatch.computeIfAbsent(matchId, ignored -> new AtomicLong(0)).incrementAndGet();
    }

    private void append(Long matchId, MatchChatMessageDto message) {
        List<MatchChatMessageDto> history = historyByMatch.computeIfAbsent(
                matchId, ignored -> Collections.synchronizedList(new ArrayList<>()));
        synchronized (history) {
            history.add(message);
            if (history.size() > MAX_HISTORY_SIZE) {
                history.remove(0);
            }
        }
    }
}
