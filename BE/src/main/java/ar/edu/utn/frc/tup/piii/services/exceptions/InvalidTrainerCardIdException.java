package ar.edu.utn.frc.tup.piii.services.exceptions;

/** Lanzada cuando trainerCardId no corresponde a una carta de modo 'deck'. Mapeada a HTTP 400. */
public class InvalidTrainerCardIdException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public InvalidTrainerCardIdException(String message) {
        super(message);
    }
}
