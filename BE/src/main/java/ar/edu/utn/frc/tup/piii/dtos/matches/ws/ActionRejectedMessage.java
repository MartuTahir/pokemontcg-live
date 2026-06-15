package ar.edu.utn.frc.tup.piii.dtos.matches.ws;

import lombok.Builder;

/**
 * Payload sent to {@code /user/queue/errors} when a {@code PlayerActionMessage}
 * cannot be processed. The {@code errorCode} is the stable handle for the FE
 * to react on; {@code reason} is the human-readable Spanish message — already
 * sanitised, never a stack trace.
 *
 * <p>{@code actionType} can be {@code null} when the payload could not be
 * deserialised into a known action.</p>
 */
@Builder
public record ActionRejectedMessage(
        Long matchId,
        String actionType,
        ErrorCode errorCode,
        String reason) {
}
