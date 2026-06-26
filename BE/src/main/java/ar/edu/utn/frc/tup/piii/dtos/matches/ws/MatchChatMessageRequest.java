package ar.edu.utn.frc.tup.piii.dtos.matches.ws;

/**
 * Payload sent by the client when posting a chat message inside a match.
 *
 * <p>The transport keeps the shape intentionally small: the authenticated
 * principal determines who is speaking, and the match id comes from the STOMP
 * destination.</p>
 */
public record MatchChatMessageRequest(String text) {
}
