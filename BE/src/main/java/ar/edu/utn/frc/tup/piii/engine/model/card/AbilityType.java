package ar.edu.utn.frc.tup.piii.engine.model.card;

/**
 * Discriminates between Pokémon abilities that fire automatically (PASSIVE) and
 * those the owner must declare as an action (ACTIVE). The engine only processes
 * PASSIVE abilities autonomously; ACTIVE ones go through {@code UseAbilityAction}.
 */
public enum AbilityType {
    PASSIVE,
    ACTIVE
}
