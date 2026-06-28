package ar.edu.utn.frc.tup.piii.engine.turn;

import ar.edu.utn.frc.tup.piii.engine.knockout.KnockoutEvent;
import ar.edu.utn.frc.tup.piii.engine.knockout.KnockoutOutcome;
import ar.edu.utn.frc.tup.piii.engine.knockout.PrizeReward;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.MatchState;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import ar.edu.utn.frc.tup.piii.engine.model.state.TurnPhase;
import ar.edu.utn.frc.tup.piii.engine.event.ModifierExpiredEvent;
import ar.edu.utn.frc.tup.piii.engine.modifier.ActiveModifier;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

/**
 * BETWEEN_TURNS phase (RF-01b entre turnos): processes the special conditions in
 * the RF-01e order, resolves any Pokémon Knocked Out by that damage via the
 * {@link ar.edu.utn.frc.tup.piii.engine.knockout.KnockoutResolver} (RF-01d/RF-01f),
 * and asks the {@link ar.edu.utn.frc.tup.piii.engine.victory.VictoryConditionChecker}
 * whether the match has ended (RF-01f), in that fixed order.
 *
 * <p>The KO aftermath (discard, prize, pending Active replacement) lives in the
 * shared resolver, not here — so the between-turns path and the attack path apply
 * the exact same rules.</p>
 */
final class BetweenTurnsState implements TurnState {

    static final BetweenTurnsState INSTANCE = new BetweenTurnsState();

    private BetweenTurnsState() {
    }

    @Override
    public TurnPhase phase() {
        return TurnPhase.BETWEEN_TURNS;
    }

    @Override
    public void onEnter(GameState state, TurnContext context) {
        context.statusEffectManager().processBetweenTurns(state);
        
        decrementAndSweepModifiers(state, context);

        KnockoutOutcome outcome = context.knockoutResolver().resolve(state);
        context.victoryConditionChecker().check(state)
                .ifPresent(result -> state.setMatchState(MatchState.FINISHED));
        if (state.getMatchState() == MatchState.FINISHED) {
            return;
        }
        // #407 — registramos los pendientes de reemplazo si quedaron Pokémon sin activo.
        if (!outcome.awaitingActiveReplacement().isEmpty()) {
            state.setPendingPromotions(EnumSet.copyOf(outcome.awaitingActiveReplacement()));
        }
        // #409 — contamos los premios que el rival (currentPlayer) gana por los
        // KOs producidos por status effects (veneno/quemado matando al activo
        // o un Pokémon de banca). El premio NO se mueve a la mano todavía;
        // espera a un TakePrizeAction.
        // #537 — EX y MEGA_EX otorgan 2 premios; el resto otorga 1 (PrizeReward).
        int prizesOwed = outcome.knockouts().stream()
                .filter(KnockoutEvent::prizeTaken)
                .mapToInt(ko -> PrizeReward.forKnockout(ko.pokemon().getType()))
                .sum();
        if (prizesOwed > 0) {
            state.setPendingPrizeSelections(state.getPendingPrizeSelections() + prizesOwed);
        }
        // Orden de pausa: AWAIT_PRIZE_SELECTION primero, después AWAIT_REPLACEMENT.
        // DefaultTurnManager.endTurn detecta cualquiera de las dos y no transfiere
        // el turno hasta que el flujo de pausa se complete.
        if (state.getPendingPrizeSelections() > 0) {
            state.setCurrentPhase(TurnPhase.AWAIT_PRIZE_SELECTION);
        } else if (!state.getPendingPromotions().isEmpty()) {
            state.setCurrentPhase(TurnPhase.AWAIT_REPLACEMENT);
        }
    }

    private void decrementAndSweepModifiers(GameState state, TurnContext context) {
        Player endedPlayer = state.getCurrentPlayer();
        for (PlayerState playerState : state.getPlayers().values()) {
            if (playerState.getActivePokemon() != null) {
                processModifiersForCard(playerState.getActivePokemon(), endedPlayer, context);
            }
            if (playerState.getBench() != null) {
                for (CardInPlay card : playerState.getBench()) {
                    if (card != null) {
                        processModifiersForCard(card, endedPlayer, context);
                    }
                }
            }
        }
    }

    private void processModifiersForCard(CardInPlay card, Player endedPlayer, TurnContext context) {
        List<ActiveModifier> currentModifiers = card.getActiveModifiers();
        if (currentModifiers != null) {
            for (int i = 0; i < currentModifiers.size(); i++) {
                ActiveModifier modifier = currentModifiers.get(i);
                if (modifier.owner() == endedPlayer) {
                    currentModifiers.set(i, modifier.decrement());
                }
            }
            List<ActiveModifier> expired = new ArrayList<>();
            for (ActiveModifier modifier : new ArrayList<>(currentModifiers)) {
                if (modifier.turnsRemaining() <= 0) {
                    expired.add(modifier);
                }
            }
            card.removeExpired();
            for (ActiveModifier modifier : expired) {
                context.matchEventPublisher().publish(new ModifierExpiredEvent(
                        endedPlayer, card.getCard(), modifier.getClass().getSimpleName()));
            }
        }
    }

    @Override
    public TurnState next() {
        throw new IllegalStateException(
                "BETWEEN_TURNS hands the turn to the opponent; it has no advancePhase transition");
    }
}
