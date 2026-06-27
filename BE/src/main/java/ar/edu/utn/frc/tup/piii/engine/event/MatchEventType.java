package ar.edu.utn.frc.tup.piii.engine.event;

/**
 * Kinds of relevant match events broadcast to both clients (RF-06, Observer).
 */
public enum MatchEventType {

    // RF-01a — interactive match setup (#349).
    /** Asks a specific player to choose HEADS or TAILS (15 s timeout). */
    COIN_FLIP_QUESTION,
    MULLIGAN_DECLARED,
    MULLIGAN_BONUS_DRAWN,
    COIN_FLIP_RESOLVED,
    /** Asks the coin-flip winner to decide who takes the first turn (15 s timeout). */
    CHOOSE_STARTER_QUESTION,
    /** Both players may now place their Active Pokémon (30 s timeout). */
    SETUP_PLACEMENT_START,
    MATCH_SETUP_COMPLETED,

    TURN_STARTED,
    ATTACK_RESOLVED,
    CONDITION_APPLIED,
    /** An attack effect drew one or more cards from the attacker's deck into
     *  their hand (#461). Carries who drew and how many. */
    CARD_DRAWN,
    /** An activated Pokemon ability resolved successfully (#504). */
    ABILITY_USED,
    /** An attack effect of the Heal family (#460) restored HP to a Pokemon (RF-01c step 7). */
    HEALED,
    KNOCKOUT,
    PRIZE_TAKEN,
    /** A Trainer/Item/Stadium/Tool card was played (#402). Carries the played card id
     *  and, when the effect targeted a Pokémon or a discard card, its name. */
    PLAY_CARD,
    /** An Energy card was manually attached from hand to a Pokemon (#529). */
    ENERGY_ATTACHED,
    /** A card effect dealt damage outside the attack-resolution event (#529). */
    EFFECT_DAMAGE,
    /** The match ended by rules (#452, RF-01f). Carries winner + VictoryReason. */
    MATCH_FINISHED,
    SUDDEN_DEATH_ROUND_START,
    /** An energy card was moved from a Pokémon's attached energies to the owner's discard pile
     *  by an attack effect (#462). Degrades to type-only in the FE message mapper intentionally. */
    ENERGY_DISCARDED
}
