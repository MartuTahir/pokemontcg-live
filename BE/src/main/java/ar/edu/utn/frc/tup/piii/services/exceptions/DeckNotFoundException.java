package ar.edu.utn.frc.tup.piii.services.exceptions;

/**
 * Raised when the requested deck does not exist for the current user.
 *
 * <p>This is also the exception thrown when the deck exists but belongs to
 * another user: ownership leaks are avoided by serving the same 404 in both
 * cases (security-by-obscurity for the deck namespace).</p>
 */
public class DeckNotFoundException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public DeckNotFoundException(String message) {
        super(message);
    }
}
