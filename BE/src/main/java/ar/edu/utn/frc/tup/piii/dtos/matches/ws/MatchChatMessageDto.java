package ar.edu.utn.frc.tup.piii.dtos.matches.ws;

import java.time.Instant;

/**
 * Chat message broadcast to both players and returned by the history endpoint.
 */
public record MatchChatMessageDto(
        long seq,
        Long matchId,
        Long senderId,
        String senderUsername,
        String text,
        Instant sentAt) {
}
