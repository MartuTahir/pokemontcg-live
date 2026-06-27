package ar.edu.utn.frc.tup.piii.clients.pokemontcg.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * A single ability entry as returned by the pokemontcg.io v2 API.
 *
 * <p>The API field {@code type} carries a raw English string (e.g. {@code "Ability"},
 * {@code "Pokémon Power"}) — it is NOT the engine's {@link
 * ar.edu.utn.frc.tup.piii.engine.model.card.AbilityType} enum. Classification
 * (ACTIVATED / PASSIVE) is resolved at import time by
 * {@code PokemonTcgCardMapper.ABILITY_TYPE_CLASSIFICATION_TABLE} using the compound
 * key {@code cardId|name}.</p>
 *
 * <p>Stored verbatim in the intermediate serialization before classification; see
 * {@code AbilityJsonRecord} in {@code PokemonTcgCardMapper} for the on-disk schema.</p>
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record PokemonTcgAbilityDto(
        String name,
        String text,
        String type) {
}
