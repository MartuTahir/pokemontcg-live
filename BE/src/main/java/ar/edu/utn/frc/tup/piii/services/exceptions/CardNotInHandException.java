package ar.edu.utn.frc.tup.piii.services.exceptions;

/** Lanzada cuando la carta indicada no está en la mano del jugador. Mapeada a HTTP 403. */
public class CardNotInHandException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public CardNotInHandException(String message) {
        super(message);
    }
}
