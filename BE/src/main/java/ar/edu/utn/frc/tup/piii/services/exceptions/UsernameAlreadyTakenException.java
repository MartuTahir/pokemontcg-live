package ar.edu.utn.frc.tup.piii.services.exceptions;

/**
 * Thrown by {@code AuthService.register} when the requested username is
 * already persisted. Translated to {@code 409 Conflict} by the controller
 * advice.
 */
public class UsernameAlreadyTakenException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public UsernameAlreadyTakenException(String username) {
        super("El nombre de usuario '" + username + "' ya está tomado.");
    }
}
