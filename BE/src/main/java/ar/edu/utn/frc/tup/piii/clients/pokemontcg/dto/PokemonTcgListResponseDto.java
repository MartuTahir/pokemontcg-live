package ar.edu.utn.frc.tup.piii.clients.pokemontcg.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;

/**
 * Top-level response from {@code GET /v2/cards} on pokemontcg.io.
 *
 * <p>{@code totalCount} is the number of cards matching the query across all
 * pages; {@link ar.edu.utn.frc.tup.piii.clients.pokemontcg.PokemonTcgClient}
 * uses it to know when to stop paginating.</p>
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record PokemonTcgListResponseDto(
        List<PokemonTcgCardDto> data,
        int page,
        int pageSize,
        int count,
        int totalCount) {
}
