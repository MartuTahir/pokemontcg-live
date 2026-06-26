package ar.edu.utn.frc.tup.piii.clients.tcgdex.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;

/**
 * Subset of the TCGDex card response that we care about.
 * Only attacks are needed — the image URL is built from the CDN pattern, not parsed from the API.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record TcgDexCardDto(List<TcgDexAttackDto> attacks) {
}
