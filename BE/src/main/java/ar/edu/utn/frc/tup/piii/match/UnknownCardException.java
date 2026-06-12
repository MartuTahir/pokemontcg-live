package ar.edu.utn.frc.tup.piii.match;

/**
 * Raised when {@link CardRegistry#forId(String)} is asked for a card id that has
 * no row in the local xy1 cache. Failing fast with a clear message (rather than
 * returning {@code null}) surfaces deck/data inconsistencies at the boundary
 * instead of letting a {@code null} card corrupt the game state downstream.
 */
public class UnknownCardException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public UnknownCardException(String id) {
        super("No card found for id '" + id + "' in the local xy1 cache");
    }
}
