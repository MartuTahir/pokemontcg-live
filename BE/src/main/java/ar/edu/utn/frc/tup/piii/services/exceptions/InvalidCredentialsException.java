package ar.edu.utn.frc.tup.piii.services.exceptions;

/**
 * Thrown by {@code AuthService.login} when the user does not exist OR the
 * password does not match. Both paths share the same message on purpose:
 * leaking which one failed lets an attacker enumerate valid usernames.
 * Translated to {@code 401 Unauthorized} by the controller advice.
 */
public class InvalidCredentialsException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private static final String MESSAGE = "Credenciales inválidas.";

    public InvalidCredentialsException() {
        super(MESSAGE);
    }
}
