package ar.edu.utn.frc.tup.piii.engine.effect;

/**
 * Controls how many energy cards {@link DiscardEnergyEffect} removes from
 * a Pokémon's attached energies during the RF-01c post-damage step.
 */
public enum DiscardMode {
    /** Discard every energy card that matches the filter (ignores the amount field). */
    ALL,
    /** Discard up to {@code amount} matching energy cards in encounter order. */
    AMOUNT
}
