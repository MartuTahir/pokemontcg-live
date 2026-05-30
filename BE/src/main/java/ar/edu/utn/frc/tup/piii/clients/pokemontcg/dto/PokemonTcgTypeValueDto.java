package ar.edu.utn.frc.tup.piii.clients.pokemontcg.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Shared shape for {@code weaknesses[]} and {@code resistances[]} entries.
 *
 * <p>The API returns multiplier/decrement values like {@code "×2"} or
 * {@code "-20"}. {@link ar.edu.utn.frc.tup.piii.entities.CardEntity} only
 * keeps the {@code type}; {@code value} is captured here for completeness but
 * intentionally not persisted.</p>
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record PokemonTcgTypeValueDto(String type, String value) {
}
