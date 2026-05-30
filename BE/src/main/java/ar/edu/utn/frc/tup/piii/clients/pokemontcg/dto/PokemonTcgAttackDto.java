package ar.edu.utn.frc.tup.piii.clients.pokemontcg.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;

/**
 * A single attack on a Pokémon card.
 *
 * <p>Stored verbatim by the importer (#15) as the {@code attacks_json} blob on
 * {@link ar.edu.utn.frc.tup.piii.entities.CardEntity}; the engine parses it
 * lazily when resolving an attack.</p>
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record PokemonTcgAttackDto(
        String name,
        List<String> cost,
        Integer convertedEnergyCost,
        String damage,
        String text) {
}
