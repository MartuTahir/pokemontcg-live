package ar.edu.utn.frc.tup.piii.services.exceptions;

/**
 * Raised when a player tries to join a match that is no longer accepting a
 * second player: it already has two players or it is not in {@code WAITING}
 * anymore. Mapped to {@code HTTP 409} ({@code MATCH_FULL}).
 */
public class MatchFullException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public MatchFullException(String message) {
        super(message);
    }
}
