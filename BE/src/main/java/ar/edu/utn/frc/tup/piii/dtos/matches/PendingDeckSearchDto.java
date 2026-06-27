package ar.edu.utn.frc.tup.piii.dtos.matches;

import java.util.List;
import lombok.Builder;

/**
 * Surfaced in {@link MatchStateDto} for the current player (attacker) while
 * the engine is paused at {@code AWAIT_DECK_SEARCH} (#464 Cat. B). The FE
 * uses this to render the deck-picker UI and dispatch a
 * {@code DeckSearchResult} action once the player selects cards.
 *
 * <p>Only the current player's perspective includes this object — the
 * opponent's DTO gets {@code null}, so no deck content leaks.</p>
 */
@Builder
public record PendingDeckSearchDto(
        /** Maximum number of cards the player may select (may select fewer). */
        int maxCount,
        /**
         * Human-parseable filter description: {@code "any"},
         * {@code "byName:Frogadier"}, or {@code "basicEnergy:FAIRY"}.
         */
        String filterDescription,
        /** Where the selected cards will be placed: {@code "HAND"}, {@code "BENCH"}, or {@code "ATTACH_TO_ANY"}. */
        String destination,
        /** IDs of the current player's deck cards that satisfy the filter. */
        List<String> eligibleCardIds
) {}
