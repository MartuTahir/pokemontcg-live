package ar.edu.utn.frc.tup.piii.engine.model.state;

/**
 * Sub-phases of the interactive match setup (RF-01a).
 *
 * <p>Only meaningful while {@link MatchState#SETUP} is active. Transitions:
 * {@code COIN_FLIP_PENDING → CHOOSE_STARTER_PENDING → PLACEMENT_PENDING → (ACTIVE)}.</p>
 */
public enum SetupPhase {

    /** Waiting for the chosen player to pick HEADS or TAILS (15 s timeout). */
    COIN_FLIP_PENDING,

    /** Coin flipped; waiting for the winner to decide who takes the first turn (15 s timeout). */
    CHOOSE_STARTER_PENDING,

    /**
     * Opening hands were dealt and at least one player declared mulligan; waiting
     * for eligible opponents to choose how many bonus cards to draw.
     */
    MULLIGAN_BONUS_PENDING,

    /**
     * Cards and prizes dealt; both players must place at least one Basic Pokémon
     * as their Active before the match can begin (30 s timeout).
     */
    PLACEMENT_PENDING
}
