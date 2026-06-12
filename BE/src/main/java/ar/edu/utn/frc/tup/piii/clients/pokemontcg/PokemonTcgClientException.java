package ar.edu.utn.frc.tup.piii.clients.pokemontcg;

/**
 * Raised by {@link PokemonTcgClient} when a call to pokemontcg.io cannot be
 * completed (network failure, exhausted retries, or unexpected HTTP error).
 *
 * <p>Unchecked so the importer (#15) can wrap it in a domain failure response
 * without polluting method signatures.</p>
 */
public class PokemonTcgClientException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public PokemonTcgClientException(String message, Throwable cause) {
        super(message, cause);
    }

    public PokemonTcgClientException(String message) {
        super(message);
    }
}
