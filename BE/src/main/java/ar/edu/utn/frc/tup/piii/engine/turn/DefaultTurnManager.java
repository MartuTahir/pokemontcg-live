package ar.edu.utn.frc.tup.piii.engine.turn;

import ar.edu.utn.frc.tup.piii.engine.knockout.KnockoutResolver;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.MatchState;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import ar.edu.utn.frc.tup.piii.engine.model.state.TurnPhase;
import ar.edu.utn.frc.tup.piii.engine.status.StatusEffectManager;
import ar.edu.utn.frc.tup.piii.engine.victory.VictoryConditionChecker;

/**
 * Default {@link TurnManager}. Drives the turn through its phases using the
 * State pattern (GoF, RNF-04): each {@link TurnState} owns the effect of its
 * phase and the only legal forward transition, so the manager never encodes the
 * {@code DRAW -> MAIN -> ATTACK} order itself and illegal {@code advancePhase}
 * calls are rejected by the states.
 *
 * <p>Plain POJO (the engine must not depend on Spring stereotypes —
 * {@code EngineIsolationArchTest}); collaborators are constructor-injected and
 * known only by their interfaces. The manager plays the State pattern's
 * <em>context</em> role, exposing those collaborators to the states via
 * {@link TurnContext}.</p>
 *
 * <p>It deliberately does <strong>not</strong> hold a {@code RuleValidator}:
 * {@code startTurn}/{@code advancePhase}/{@code endTurn} take no
 * {@code PlayerAction}, so validation belongs to the action-execution flow, not
 * to the phase machine.</p>
 */
public class DefaultTurnManager implements TurnManager, TurnContext {

    private final StatusEffectManager statusEffectManager;
    private final KnockoutResolver knockoutResolver;
    private final VictoryConditionChecker victoryConditionChecker;
    private final MatchEventPublisher matchEventPublisher;

    /**
     * @param statusEffectManager     processes special conditions between turns (RF-01e)
     * @param knockoutResolver        resolves Pokémon Knocked Out by that damage (RF-01d/RF-01f)
     * @param victoryConditionChecker signals match end after a phase mutates the board (RF-01f)
     */
    public DefaultTurnManager(StatusEffectManager statusEffectManager,
                              KnockoutResolver knockoutResolver,
                              VictoryConditionChecker victoryConditionChecker,
                              MatchEventPublisher matchEventPublisher) {
        this.statusEffectManager = statusEffectManager;
        this.knockoutResolver = knockoutResolver;
        this.victoryConditionChecker = victoryConditionChecker;
        this.matchEventPublisher = matchEventPublisher;
    }

    @Override
    public void startTurn(GameState state) {
        PlayerState current = state.getPlayers().get(state.getCurrentPlayer());
        resetTurnFlags(current);
        state.setCurrentPhase(TurnPhase.DRAW);
        DrawState.INSTANCE.onEnter(state, this);
    }

    @Override
    public void advancePhase(GameState state) {
        TurnState next = stateFor(state.getCurrentPhase()).next();
        state.setCurrentPhase(next.phase());
        next.onEnter(state, this);
    }

    @Override
    public void endTurn(GameState state) {
        state.setCurrentPhase(TurnPhase.BETWEEN_TURNS);
        BetweenTurnsState.INSTANCE.onEnter(state, this);
        if (state.getMatchState() == MatchState.FINISHED) {
            return;
        }
        // #407 / #409 — si onEnter detectó KOs por status effects, la fase
        // pudo quedar en AWAIT_PRIZE_SELECTION (atacante elige premio) o
        // AWAIT_REPLACEMENT (KO'd elige reemplazo). En cualquiera de los dos
        // casos no transferimos el turno: el handler del action correspondiente
        // resume el flujo.
        if (state.getCurrentPhase() == TurnPhase.AWAIT_REPLACEMENT
                || state.getCurrentPhase() == TurnPhase.AWAIT_PRIZE_SELECTION) {
            return;
        }
        passTurnToOpponent(state);
    }

    @Override
    public StatusEffectManager statusEffectManager() {
        return statusEffectManager;
    }

    @Override
    public KnockoutResolver knockoutResolver() {
        return knockoutResolver;
    }

    @Override
    public VictoryConditionChecker victoryConditionChecker() {
        return victoryConditionChecker;
    }

    @Override
    public MatchEventPublisher matchEventPublisher() {
        return matchEventPublisher;
    }

    /** Maps the live phase to its State-pattern state. */
    private TurnState stateFor(TurnPhase phase) {
        return switch (phase) {
            case DRAW -> DrawState.INSTANCE;
            case MAIN -> MainState.INSTANCE;
            case ATTACK -> AttackState.INSTANCE;
            case BETWEEN_TURNS -> BetweenTurnsState.INSTANCE;
            case AWAIT_REPLACEMENT -> AwaitReplacementState.INSTANCE;
            case AWAIT_PRIZE_SELECTION -> AwaitPrizeSelectionState.INSTANCE;
            case AWAIT_FORCED_SWITCH -> AwaitForcedSwitchState.INSTANCE;
            case AWAIT_DECK_SEARCH -> AwaitDeckSearchState.INSTANCE;
        };
    }

    /**
     * Hands the turn to the opponent: advances the turn counter and switches the
     * active player. The next {@code startTurn} call drives that player's DRAW.
     */
    private void passTurnToOpponent(GameState state) {
        Player next = state.getCurrentPlayer().opponent();
        state.setCurrentPlayer(next);
        state.setTurnNumber(state.getTurnNumber() + 1);
    }

    /**
     * Clears the once-per-turn flags and the "entered play this turn" mark so the
     * starting player's new turn begins clean (RF-01b). {@code CardInPlay}
     * delegates the reset of {@code enteredPlayThisTurn} to the TurnManager.
     */
    private void resetTurnFlags(PlayerState player) {
        player.setEnergyAttachedThisTurn(false);
        player.setRetreatedThisTurn(false);
        player.setSupporterPlayedThisTurn(false);
        player.setStadiumPlayedThisTurn(false);
        clearPokemonTurnState(player.getActivePokemon());
        player.getBench().forEach(this::clearPokemonTurnState);
    }

    private void clearPokemonTurnState(CardInPlay pokemon) {
        if (pokemon != null) {
            pokemon.setEnteredPlayThisTurn(false);
            pokemon.getAbilitiesUsedThisTurn().clear();
        }
    }
}
