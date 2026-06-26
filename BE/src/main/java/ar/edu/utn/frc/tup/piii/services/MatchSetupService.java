package ar.edu.utn.frc.tup.piii.services;

/**
 * Initiates the RF-01a interactive match setup (#349).
 *
 * <p>When the second player joins, this service builds and shuffles both decks,
 * persists the initial {@code GameState} with
 * {@code setupPhase = COIN_FLIP_PENDING}, publishes a
 * {@code COIN_FLIP_QUESTION} event to the chosen player, and schedules the
 * 15 s timeout. The match remains in {@code SETUP} status; the subsequent
 * interactive steps (CHOOSE_SIDE, CHOOSE_STARTER, PLACE_ACTIVE_SETUP) are
 * handled by {@link MatchSetupActionService}.</p>
 */
public interface MatchSetupService {

    /**
     * Kicks off the interactive RF-01a setup for the given match.
     *
     * @param matchId the match already in {@code SETUP} with both players joined
     */
    void startCoinFlip(Long matchId);
}
