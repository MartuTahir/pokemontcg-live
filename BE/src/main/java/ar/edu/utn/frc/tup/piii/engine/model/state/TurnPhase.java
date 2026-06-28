package ar.edu.utn.frc.tup.piii.engine.model.state;

/**
 * Phases of a single turn, in strict order (State pattern, RNF-04).
 *
 * <p>Order and rules defined in RF-01b. The {@code TurnManager} controls the
 * transitions {@code DRAW -> MAIN -> ATTACK -> BETWEEN_TURNS}. The
 * {@link #AWAIT_REPLACEMENT} phase is a pause triggered when an Active Pokémon
 * is Knocked Out and its owner still has a Bench to promote from (#407); it sits
 * outside the linear order and resumes the previous flow once every owed
 * promotion is satisfied.</p>
 */
public enum TurnPhase {

    /** Mandatory draw of 1 card (RF-01b fase 1). The starting player skips it on turn 1. */
    DRAW,

    /** Optional actions in any order (RF-01b fase 2). */
    MAIN,

    /** Attack with the Active Pokémon; ends the turn automatically (RF-01b fase 3). */
    ATTACK,

    /** Special conditions are processed, then KO and victory checks (RF-01b entre turnos). */
    BETWEEN_TURNS,

    /**
     * One or both players must choose a new Active from their Bench after a KO
     * (RF-01d). Until {@code GameState.pendingPromotions} drains, only
     * {@code PromoteAction}s from those players are accepted; the turn flow
     * resumes once all owed promotions are satisfied (#407).
     */
    AWAIT_REPLACEMENT,

    /**
     * The attacker must choose which Prize card to take after causing a KO
     * (RF-01f). The phase fires <strong>before</strong> {@link #AWAIT_REPLACEMENT}
     * (premio primero, reemplazo después) and only accepts
     * {@code TakePrizeAction}s from the {@code currentPlayer}; the turn flow
     * resumes once {@code GameState.pendingPrizeSelections} drains (#409).
     */
    AWAIT_PRIZE_SELECTION,

    /**
     * The defending player must switch their Active Pokémon with one of their
     * Benched Pokémon due to an attack effect (e.g. Whirlwind, Fling Away —
     * #464). Fires <strong>after</strong> {@link #AWAIT_PRIZE_SELECTION} and
     * {@link #AWAIT_REPLACEMENT} are fully drained. Only accepts a
     * {@code PromoteAction} from {@code GameState.pendingForcedSwitch}; the turn
     * flow resumes once the swap is applied and the field clears.
     */
    AWAIT_FORCED_SWITCH,

    /**
     * The attacking player must submit their deck-search card selections after
     * an attack effect that pauses the turn for a deck search (e.g. Frogadier
     * Water Duplicates, Sylveon Magical Ribbon — #464 Cat. B). Fires
     * <strong>after</strong> {@link #AWAIT_FORCED_SWITCH} is drained. Only
     * accepts a {@code DeckSearchResultAction} from {@code currentPlayer}; the
     * turn flow resumes once the cards are placed and the deck is shuffled.
     */
    AWAIT_DECK_SEARCH
}
