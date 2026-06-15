package ar.edu.utn.frc.tup.piii.services.exceptions;

/**
 * The WebSocket payload was syntactically valid but could not be mapped to a
 * concrete engine action — e.g. a card id that is not in the catalog or an
 * attack name the player's Active Pokémon does not have. The controller
 * surfaces it as an {@code ACTION_REJECTED} with {@code errorCode =
 * MALFORMED_PAYLOAD}.
 */
public class MalformedActionException extends RuntimeException {
    public MalformedActionException(String message) {
        super(message);
    }
}
