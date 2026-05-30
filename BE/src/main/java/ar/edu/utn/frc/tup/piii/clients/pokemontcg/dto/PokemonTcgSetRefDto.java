package ar.edu.utn.frc.tup.piii.clients.pokemontcg.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Slice of the API {@code set} object kept for mapping into
 * {@link ar.edu.utn.frc.tup.piii.entities.CardEntity#getSetCode()}.
 *
 * <p>The API ships a richer object (name, series, printedTotal, ptcgoCode,
 * releaseDate, ...); only {@code id} is required by the importer.</p>
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record PokemonTcgSetRefDto(String id) {
}
