package ar.edu.utn.frc.tup.piii.engine.victory;

import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import ar.edu.utn.frc.tup.piii.engine.model.state.TurnPhase;
import java.util.Objects;
import java.util.Optional;

/**
 * Default {@link VictoryConditionChecker}: evaluates the three victory conditions
 * of RF-01f over an in-progress {@link GameState} and reports sudden death when
 * both players would win at once.
 *
 * <p>This component only <strong>signals</strong> the outcome — it never mutates
 * the match. Reacting to the result (declaring the winner, or dealing the
 * single-prize tie-break match for {@link VictoryReason#SUDDEN_DEATH}) is the
 * caller's responsibility (TurnManager / MatchService).</p>
 */
public class DefaultVictoryConditionChecker implements VictoryConditionChecker {

    @Override
    public Optional<VictoryResult> check(GameState state) {
        VictoryReason oneReason = winningReasonFor(Player.ONE, state);
        VictoryReason twoReason = winningReasonFor(Player.TWO, state);

        boolean oneWins = oneReason != null;
        boolean twoWins = twoReason != null;

        // Both players meet a victory condition simultaneously → no single winner
        // yet, a sudden-death tie-break begins (RF-01f).
        if (oneWins && twoWins) {
            return Optional.of(new VictoryResult(null, VictoryReason.SUDDEN_DEATH));
        }
        if (oneWins) {
            return Optional.of(new VictoryResult(Player.ONE, oneReason));
        }
        if (twoWins) {
            return Optional.of(new VictoryResult(Player.TWO, twoReason));
        }
        return Optional.empty();
    }

    /**
     * The reason {@code player} has won, or {@code null} if they have not yet.
     */
    private VictoryReason winningReasonFor(Player player, GameState state) {
        PlayerState self = state.getPlayers().get(player);
        PlayerState opponent = state.getPlayers().get(player.opponent());

        // Victoria por Premios: tomó su última carta de Premio (RF-01f).
        if (self != null && self.getPrizeCards().isEmpty()) {
            return VictoryReason.PRIZES_DEPLETED;
        }
        // Victoria por KO total: el oponente no tiene Pokémon para reemplazar (RF-01f).
        if (opponent != null && hasNoPokemonInPlay(opponent)) {
            return VictoryReason.OPPONENT_NO_POKEMON;
        }
        // Victoria porque el oponente intentó robar con el mazo vacío (RF-01f).
        if (deckedOut(player.opponent(), state)) {
            return VictoryReason.DECK_OUT;
        }
        return null;
    }

    /** A player has no Pokémon in play when neither the Active spot nor the Bench holds one. */
    private boolean hasNoPokemonInPlay(PlayerState p) {
        return p.getActivePokemon() == null
                && p.getBench().stream().noneMatch(Objects::nonNull);
    }

    /**
     * Whether {@code player} just failed a mandatory draw: it is their turn, the
     * DRAW phase, and their deck is empty — except on the starting player's first
     * turn, when no card is drawn (RF-01b). Self-contained: it does not rely on
     * the TurnManager getting that exception right.
     */
    private boolean deckedOut(Player player, GameState state) {
        if (state.getCurrentPhase() != TurnPhase.DRAW || state.getCurrentPlayer() != player) {
            return false;
        }
        PlayerState p = state.getPlayers().get(player);
        if (p == null || !p.getDeckPile().isEmpty()) {
            return false;
        }
        boolean starterFirstTurn = state.getTurnNumber() == 1
                && state.getCurrentPlayer() == state.getStartingPlayer();
        return !starterFirstTurn;
    }
}
