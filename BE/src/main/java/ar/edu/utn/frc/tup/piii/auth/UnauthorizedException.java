package ar.edu.utn.frc.tup.piii.auth;

/**
 * Thrown when a request reaches an endpoint that requires an authenticated
 * user but none was supplied (no valid JWT, or the authenticated id resolves to
 * no persisted user). Mapped to {@code HTTP 401} by the exception handler.
 */
public class UnauthorizedException extends RuntimeException {

    public UnauthorizedException(String message) {
        super(message);
    }
}
