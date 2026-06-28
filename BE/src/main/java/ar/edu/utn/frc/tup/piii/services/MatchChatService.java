package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.dtos.matches.ws.MatchChatMessageDto;
import ar.edu.utn.frc.tup.piii.dtos.matches.ws.MatchChatMessageRequest;
import java.util.List;

/**
 * Business orchestration for in-match chat: validates access, stores a bounded
 * history while the match is active and returns the broadcast payload.
 */
public interface MatchChatService {

    /** Returns the current chat history for a participant. */
    List<MatchChatMessageDto> getHistory(Long matchId, Long userId);

    /** Validates and stores a new chat message. */
    MatchChatResult send(Long matchId, Long userId, MatchChatMessageRequest request);

    sealed interface MatchChatResult permits MatchChatResult.Accepted, MatchChatResult.Rejected {
        record Accepted(MatchChatMessageDto message) implements MatchChatResult {
        }

        record Rejected(
                ar.edu.utn.frc.tup.piii.dtos.matches.ws.ErrorCode errorCode,
                String reason,
                String actionType) implements MatchChatResult {
        }
    }
}
