package ar.edu.utn.frc.tup.piii.engine.action;

import ar.edu.utn.frc.tup.piii.engine.model.state.Player;

/**
 * An attempt by a player to do something during their turn. Concrete actions
 * live as records in this package (RF-01b action table).
 *
 * <p>The {@code RuleValidator} approves or rejects a {@code PlayerAction} against
 * the current {@code GameState} before it is executed (RF-01, RF-03: the backend
 * is the single source of truth).</p>
 *
 * <h2>Why sealed instead of a Visitor</h2>
 * <p>The action set is bounded by the RF-01b action table — it grows slowly and
 * only when the rules themselves change. The operations over it (validate today,
 * execute and log next) are also few. The classic Visitor pattern would force an
 * {@code accept(visitor)} on every record plus a visitor interface with one
 * method per type, just to gain compile-time exhaustivity. Java 21 pattern
 * matching on a {@code sealed} hierarchy gives the SAME exhaustivity check with
 * a plain {@code switch (action)} and zero boilerplate. We choose Visitor only
 * when operations grow faster than the type set; that is not this case.</p>
 */
public sealed interface PlayerAction
        permits PlaceBasicAction,
                EvolveAction,
                AttachEnergyAction,
                PlayTrainerAction,
                UseAbilityAction,
                RetreatAction,
                AttackAction,
                EndTurnAction,
                PromoteAction,
                TakePrizeAction,
                DeckSearchResultAction {

    /**
     * Categories of player action, aligned with the RF-01b action table. Kept
     * as a flat enum (in addition to the sealed types) so other components can
     * reason about the action's category without needing to pattern-match —
     * e.g. {@code EngineDomainContractTest} locks the catalog, and the
     * phase-binding layer of the validator switches on it.
     */
    enum Type {
        PLACE_BASIC,
        EVOLVE,
        ATTACH_ENERGY,
        PLAY_TRAINER,
        USE_ABILITY,
        RETREAT,
        ATTACK,
        END_TURN,
        PROMOTE,
        TAKE_PRIZE,
        /** #464 — player submits deck-search card selections during AWAIT_DECK_SEARCH. */
        DECK_SEARCH_RESULT
    }

    /** @return the player attempting the action */
    Player actor();

    /** @return the category of this action */
    Type type();
}
