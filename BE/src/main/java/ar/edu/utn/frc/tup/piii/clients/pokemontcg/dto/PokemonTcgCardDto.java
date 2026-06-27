package ar.edu.utn.frc.tup.piii.clients.pokemontcg.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;

/**
 * A single card as returned by pokemontcg.io v2.
 *
 * <p>Holds the fields the importer (#15) needs to populate
 * {@link ar.edu.utn.frc.tup.piii.entities.CardEntity}. Unmapped API fields
 * (rules, flavorText, tcgplayer, cardmarket, ...) are tolerated via
 * {@code @JsonIgnoreProperties}.</p>
 *
 * <ul>
 *   <li>{@code hp} arrives as a {@code String} (e.g. "70"); the mapper parses it.</li>
 *   <li>{@code images.large} URL; the {@code small} variant is ignored.</li>
 *   <li>Trainer/Energy cards have {@code null} {@code hp}, {@code types},
 *       {@code attacks}, {@code weaknesses}, {@code resistances},
 *       {@code convertedRetreatCost}.</li>
 * </ul>
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record PokemonTcgCardDto(
        String id,
        String name,
        String supertype,
        List<String> subtypes,
        String evolvesFrom,
        String hp,
        List<String> types,
        List<PokemonTcgAttackDto> attacks,
        List<PokemonTcgAbilityDto> abilities,
        List<PokemonTcgTypeValueDto> weaknesses,
        List<PokemonTcgTypeValueDto> resistances,
        Integer convertedRetreatCost,
        Images images,
        PokemonTcgSetRefDto set,
        String number) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Images(String small, String large) {
    }
}
