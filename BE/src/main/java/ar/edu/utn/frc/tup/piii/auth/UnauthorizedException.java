package ar.edu.utn.frc.tup.piii.auth;

/**
 * Thrown when a request reaches an endpoint that requires an authenticated
 * user but none was supplied (no {@code X-User-Id} header today, or no valid
 * JWT once auth lands). Mapped to {@code HTTP 401} by the exception handler.
 */
public class UnauthorizedException extends RuntimeException {

    public UnauthorizedException(String message) {
        super(message);
    }
}
