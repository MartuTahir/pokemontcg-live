package ar.edu.utn.frc.tup.piii.services.exceptions;

/**
 * Raised when an action that requires an in-progress match (e.g. surrender) is
 * attempted on a match that has no opponent yet or has already finished. Mapped
 * to {@code HTTP 409} by the match controller's local advice.
 */
public class MatchNotInProgressException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public MatchNotInProgressException(String message) {
        super(message);
    }
}
