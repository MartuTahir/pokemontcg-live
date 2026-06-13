package ar.edu.utn.frc.tup.piii.services.exceptions;

/**
 * Raised when the requested match does not exist. Mapped to {@code HTTP 404}
 * ({@code MATCH_NOT_FOUND}) by the match controller's local advice.
 */
public class MatchNotFoundException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public MatchNotFoundException(String message) {
        super(message);
    }
}
