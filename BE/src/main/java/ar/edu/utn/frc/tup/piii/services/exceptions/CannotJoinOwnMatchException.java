package ar.edu.utn.frc.tup.piii.services.exceptions;

/**
 * Raised when a user tries to join a match they created themselves. You cannot
 * play against yourself (RNF-06). Mapped to {@code HTTP 409} with an actionable
 * message by the match controller's local advice.
 */
public class CannotJoinOwnMatchException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public CannotJoinOwnMatchException(String message) {
        super(message);
    }
}
