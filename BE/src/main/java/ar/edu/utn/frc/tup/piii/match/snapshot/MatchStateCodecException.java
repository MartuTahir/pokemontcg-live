package ar.edu.utn.frc.tup.piii.match.snapshot;

/**
 * Raised when a {@code GameState} cannot be serialized to, or reconstructed
 * from, its JSON snapshot. Signals corrupt or incompatible snapshot data — an
 * internal failure (HTTP 500), never a client error.
 */
public class MatchStateCodecException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public MatchStateCodecException(String message, Throwable cause) {
        super(message, cause);
    }
}
