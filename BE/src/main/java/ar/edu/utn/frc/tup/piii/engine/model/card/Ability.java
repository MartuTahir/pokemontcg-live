package ar.edu.utn.frc.tup.piii.engine.model.card;

/**
 * Immutable definition of a Pokémon ability as printed on the card.
 *
 * <p>Part of the card Flyweight's intrinsic state: a single canonical instance per
 * ability name is shared across all copies of the same card. The distinction between
 * PASSIVE (auto-triggered by the engine) and ACTIVE (player-declared via
 * {@code UseAbilityAction}) is carried in {@link AbilityType}.</p>
 *
 * @param name the canonical English ability name (e.g. "Spiky Shield")
 * @param type whether this ability fires automatically (PASSIVE) or requires player action (ACTIVE)
 */
public record Ability(String name, AbilityType type) {
}
