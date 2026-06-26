package ar.edu.utn.frc.tup.piii.clients.tcgdex.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * A single attack as returned by the TCGDex API (Spanish locale).
 * TCGDex uses {@code effect} for the description text, unlike pokemontcg.io which uses {@code text}.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record TcgDexAttackDto(String name, String effect) {
}
