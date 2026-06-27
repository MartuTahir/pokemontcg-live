package ar.edu.utn.frc.tup.piii.engine.model.card;

/**
 * Classification of a Pokémon ability as it appears on the card.
 *
 * <p>ACTIVATED abilities require the player to explicitly announce their use
 * during their turn (e.g. "Mystical Fire" — Delphox xy1-26). PASSIVE abilities
 * take effect automatically and cannot be voluntarily triggered (e.g. "Spiky
 * Shield" — Chesnaught xy1-14).
 *
 * <p>This is the single classification source of truth for XY1 abilities;
 * {@code PokemonTcgCardMapper.ABILITY_TYPE_CLASSIFICATION_TABLE} holds the 10
 * locked entries that resolve raw API ability names to these values at import time.
 */
public enum AbilityType {
    ACTIVATED,
    PASSIVE
}
