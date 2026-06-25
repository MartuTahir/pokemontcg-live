package ar.edu.utn.frc.tup.piii.dtos.matches.ws;

/**
 * Categories of {@code ACTION_REJECTED} outcome a WebSocket client can see.
 *
 * <p>Stable identifiers — the front-end branches on these to localise error
 * messages or trigger UI reactions (e.g. {@code NOT_PARTICIPANT} bounces back
 * to the lobby, {@code RULE_VIOLATION} just surfaces the {@code reason}).</p>
 */
public enum ErrorCode {

    /** The principal is not one of the two {@code MatchPlayer}s of this match. */
    NOT_PARTICIPANT,

    /** Match exists but is not in {@code ACTIVE} status (still {@code WAITING}/{@code SETUP} or already {@code FINISHED}). */
    MATCH_NOT_ACTIVE,

    /** The {@code matchId} is unknown to the server. */
    MATCH_NOT_FOUND,

    /** The action was processed by the engine but the {@code RuleValidator} rejected it. */
    RULE_VIOLATION,

    /** The incoming payload could not be deserialized into a known action shape. */
    MALFORMED_PAYLOAD,

    /** The chat message was empty after trimming whitespace. */
    CHAT_EMPTY_MESSAGE,

    /** The chat message exceeded the allowed size. */
    CHAT_MESSAGE_TOO_LONG
}
