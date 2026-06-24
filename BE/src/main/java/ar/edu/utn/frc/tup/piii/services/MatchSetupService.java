package ar.edu.utn.frc.tup.piii.services;

/**
 * Runs RF-01a match setup (#303) — the {@code SETUP → ACTIVE} transition.
 *
 * <p>For a match that just got its second player (status {@code SETUP}), it
 * builds and shuffles both decks, deals the opening hand with the mulligan loop,
 * auto-places the Active Pokémon + Bench, deals the 6 prizes, flips a coin for
 * the starting player, and leaves the match {@code ACTIVE} on turn 1
 * ({@code DRAW}). It persists the initial snapshot and publishes the setup
 * events (mulligan / coin flip / completed) through the engine's
 * {@code MatchEventPublisher}.</p>
 *
 * <p>Facade (GoF): a single {@link #run(Long)} hides shuffle, draw, mulligan,
 * placement, prizes and the coin flip. Synchronous and CPU-only — meant to run
 * inside {@code joinMatch}'s transaction.</p>
 */
public interface MatchSetupService {

    /**
     * Executes the full RF-01a setup for the given match.
     *
     * @param matchId the match (already in {@code SETUP} with both players joined)
     */
    void run(Long matchId);
}
