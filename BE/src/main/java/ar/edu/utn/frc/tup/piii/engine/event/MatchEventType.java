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
    ENERGY_DISCARDED,
    /** An attack effect dealt direct damage to a Benched Pokémon (#463, #464) — does not
     *  trigger Weakness/Resistance. Carries who attacked, the receiving Pokémon name and HP dealt. */
    BENCH_DAMAGED,
    /** An attack effect made the attacker hurt itself (recoil, #463). Carries attacker name and HP. */
    RECOIL_APPLIED,
    /** An attack effect moved one or more damage counters between Pokémon (#464, Dark Corridor). */
    DAMAGE_COUNTERS_MOVED,
    /** An attack effect attached an Energy card from a deck or discard pile (#467). */
    ENERGY_ATTACHED_BY_EFFECT,
    /** An attack effect moved an already-attached Energy between Pokémon (#467). */
    ENERGY_MOVED,
    /** An attack effect discarded a Tool attached to a Pokémon (#468). */
    TOOL_DISCARDED,
    /** An attack effect discarded cards from the top of a deck (#468). */
    CARDS_DISCARDED_FROM_DECK,
    /** An attack effect removed all special conditions from one or more Pokémon (#471). */
    CONDITIONS_REMOVED,
    /** An attack effect shuffled a hand into the deck and drew cards (#468). */
    HAND_SHUFFLED_INTO_DECK,
    /** An attack effect installed a temporary modifier on a Pokémon (#470). */
    MODIFIER_INSTALLED,
    /** A temporary modifier expired at the end of its owner's turn (#470). */
    MODIFIER_EXPIRED,
    /** An attack cancelled Weakness/Resistance or both on the defender (#469). */
    WEAKNESS_RESISTANCE_CANCELLED,
    /** A coin-flip-driven attack effect resolved and exposed its flip result(s) (#468/#470). */
    COIN_FLIP_FOR_EFFECT,
    /** An attack effect forced the defender to switch Active Pokémon (#464). */
    FORCED_SWITCH_RESOLVED,
    /** An attack effect finished a deck search selection (#464). */
    DECK_SEARCH_RESOLVED,
    /** A passive ability fired automatically (#506). Carries ownerCardName, abilityName, effectDescription. */
    ABILITY_TRIGGERED
}
