package ar.edu.utn.frc.tup.piii.dtos.matches.ws;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;
import lombok.Builder;

/**
 * Public narration of a single engine {@code MatchEvent}, broadcast to every
 * subscriber of {@code /topic/match/{id}/events} (#218, RF-06).
 *
 * <p>Carries only public information (whose turn, what happened, remaining
 * prizes) — never a player's hand or face-down prizes. The authoritative,
 * perspective-filtered board state travels separately on each player's
 * {@code /user/queue/match/{id}/state}. Optional numeric/flag fields are
 * {@code null} for the event types that do not produce them — {@code @JsonInclude}
 * drops them from the wire so each event carries only its relevant fields;
 * {@code type} and {@code player} are the engine enum names (e.g.
 * {@code "ATTACK_RESOLVED"}, {@code "ONE"}) so the wire contract stays decoupled
 * from the engine model.</p>
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
@Builder
public record MatchEventMessage(
        String type,
        String player,
        Integer defenderDamage,
        Integer attackerSelfDamage,
        Integer cardsDrawn,
        Integer prizesRemaining,
        String condition,
        String knockedOutCardId,
        String knockedOutCardName,
        Boolean fromActive,
        Boolean awaitingReplacement,
        List<String> revealedHand,
        /** Played card id (#402: PLAY_CARD, #529: ENERGY_ATTACHED event). */
        String cardId,
        /** Played card name (#402, #529), for the FE to render in the log/registro. */
        String cardName,
        /** Name of the chosen target Pokemon/discard card (#402, #529), or null when the card had no target. */
        String targetCardName,
        /** Name of the damaged Pokemon (#529: EFFECT_DAMAGE event). */
        String damagedCardName,
        /** HP damage dealt by an effect outside attack resolution (#529: EFFECT_DAMAGE event). */
        Integer damage,
        /** Human-readable source of effect damage (#529: EFFECT_DAMAGE event). */
        String damageSourceName,
        /** Winner of the match (#452: MATCH_FINISHED event). "ONE"/"TWO", or null on SUDDEN_DEATH. */
        String winner,
        /** Why the match ended (#452: MATCH_FINISHED event). VictoryReason enum name. */
        String endReason,
        /** Round number for SUDDEN_DEATH_ROUND_START event. */
        Integer roundNumber,
        /** Name of the healed Pokémon (#460: HEALED event). */
        String healedCardName,
        /** HP restored to the healed Pokémon (#460: HEALED event). Always multiple of 10. */
        Integer healed,
        /** {@code ElementType} name of the energy that was discarded (#462: ENERGY_DISCARDED event). */
        String energyType,
        /** Public narration fields for PR2 attach/move/discard/shuffle events. */
        String action,
        String source,
        String destination,
        java.util.List<String> removedConditions,
        /** HP amount applied by a direct-damage effect — BENCH_DAMAGED, RECOIL_APPLIED (#463/#464). */
        Integer amount,
        /** Source Pokémon name in damage-counter moves (#464: DAMAGE_COUNTERS_MOVED). */
        String fromCardName,
        /** Destination Pokémon name in damage-counter moves (#464: DAMAGE_COUNTERS_MOVED). */
        String toCardName,
        /** Generic "how many" field for events that report a count of units moved (#464). */
        Integer count,
        /** Number of cards affected by deck/hand shuffles or discards. */
        Integer cardsAffected,
        /** Kind of modifier installed or expired (#470). */
        String modifierType,
        /** Pokémon whose modifier was installed or expired (#470). */
        String modifierTargetCardName,
        /** Turns remaining on the modifier when installed. */
        Integer turnsRemaining,
        /** Generic amount carried by modifier/coin-flip events. */
        Integer modifierAmount,
        /** Name of the attack associated with a flip or weakness/resistance cancel. */
        String attackName,
        /** Result of each coin flip as HEADS/TAILS. */
        java.util.List<String> flipResults,
        /** Number of heads/tails counted by the flip event. */
        Integer tally,
        /** Player affected by a forced switch resolution. */
        String defendingPlayer,
        /** Destination chosen after a forced switch. */
        String newActiveCardName,
        /** Cards selected during deck search. */
        java.util.List<String> pickedCardNames,
        /** Destination chosen during deck search. */
        String deckSearchDestination,
        /** Whether weakness was cancelled for the attack. */
        Boolean weaknessCancelled,
        /** Whether resistance was cancelled for the attack. */
        Boolean resistanceCancelled,
        /** Whether every defender modifier was cancelled for the attack. */
        Boolean allDefenderEffectsCancelled,
        /** Pokemon that used an activated ability (#504: ABILITY_USED event). */
        String sourceCardName,
        /** Activated ability name (#504: ABILITY_USED event). */
        String abilityName) {
}
