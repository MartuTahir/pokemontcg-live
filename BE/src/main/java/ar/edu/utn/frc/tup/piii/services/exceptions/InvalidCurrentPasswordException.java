package ar.edu.utn.frc.tup.piii.services.exceptions;

public class InvalidCurrentPasswordException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public InvalidCurrentPasswordException() {
        super("La contrasena actual es incorrecta.");
    }
}
