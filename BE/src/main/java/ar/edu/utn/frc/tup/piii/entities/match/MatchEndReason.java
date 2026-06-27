package ar.edu.utn.frc.tup.piii.entities.match;

/**
 * Why a match reached {@link MatchStatus#FINISHED}. Null until the match
 * finishes; required from then on. Each value maps to a distinct rule path:
 *
 * <ul>
 *   <li>{@link #PRIZES} — winner took their last Prize card (game-rules.md §RF-01f).</li>
 *   <li>{@link #KNOCKOUT} — loser had no Pokémon left in play to replace the KO'd Active (§RF-01f).</li>
 *   <li>{@link #DECK_OUT} — loser tried to draw from an empty deck (§RF-01f).</li>
 *   <li>{@link #SURRENDER} — loser resigned (scope of #126).</li>
 * </ul>
 */
public enum MatchEndReason {
    PRIZES,
    KNOCKOUT,
    DECK_OUT,
    SURRENDER,
    SUDDEN_DEATH
}
