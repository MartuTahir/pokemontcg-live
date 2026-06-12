package ar.edu.utn.frc.tup.piii.engine.victory;

/**
 * Why a match ended (RF-01f).
 */
public enum VictoryReason {

    /** A player took their last Prize card. */
    PRIZES_DEPLETED,

    /** The opponent has no Pokémon left in play to replace a Knocked Out one. */
    OPPONENT_NO_POKEMON,

    /** A player tried to draw at the start of their turn with an empty deck. */
    DECK_OUT,

    /** Both victory conditions were met simultaneously; a sudden-death match starts (RF-01f). */
    SUDDEN_DEATH
}
