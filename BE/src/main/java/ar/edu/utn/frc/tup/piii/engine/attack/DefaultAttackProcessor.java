
package ar.edu.utn.frc.tup.piii.engine.attack;

import ar.edu.utn.frc.tup.piii.engine.action.AttackAction;
import ar.edu.utn.frc.tup.piii.engine.action.ValidationResult;
import ar.edu.utn.frc.tup.piii.engine.damage.AttackResolution;
import ar.edu.utn.frc.tup.piii.engine.damage.DamageCalculator;
import ar.edu.utn.frc.tup.piii.engine.event.AttackResolvedEvent;
import ar.edu.utn.frc.tup.piii.engine.event.KnockedOutEvent;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.event.PrizeTakenEvent;
import ar.edu.utn.frc.tup.piii.engine.knockout.KnockoutEvent;
import ar.edu.utn.frc.tup.piii.engine.knockout.KnockoutOutcome;
import ar.edu.utn.frc.tup.piii.engine.knockout.KnockoutResolver;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import ar.edu.utn.frc.tup.piii.engine.model.state.TurnPhase;
import java.util.EnumSet;

/**
 * Default {@link AttackProcessor}. Plain POJO with every collaborator injected by
 * constructor (DIP, fully mockable); like the rest of the engine it must not
 * depend on Spring ({@code EngineIsolationArchTest}).
 *
 * <p>Holds the attack-resolution chain that used to live inside
 * {@code DefaultGameEngine} (#199): apply damage to both Pokémon, run the
 * knock-out resolver and publish {@link AttackResolvedEvent}, {@link
 * KnockedOutEvent} and {@link PrizeTakenEvent} through the shared {@link
 * MatchEventPublisher}.</p>
 */
public class DefaultAttackProcessor implements AttackProcessor {

    /** Each damage counter equals 10 HP (RF-01c/RF-01d). */
    private static final int HP_PER_COUNTER = 10;

    private final DamageCalculator damageCalculator;
    private final KnockoutResolver knockoutResolver;
    private final MatchEventPublisher eventPublisher;

    public DefaultAttackProcessor(
            DamageCalculator damageCalculator,
            KnockoutResolver knockoutResolver,
            MatchEventPublisher eventPublisher) {
        this.damageCalculator = damageCalculator;
        this.knockoutResolver = knockoutResolver;
        this.eventPublisher = eventPublisher;
    }

    @Override
    public ValidationResult process(GameState state, AttackAction action) {
        Player attacker = state.getCurrentPlayer();
        CardInPlay attackerActive = activePokemon(state, attacker);
        CardInPlay defenderActive = activePokemon(state, attacker.opponent());

        AttackResolution resolution =
                damageCalculator.compute(state, action.attack(), action.selectedTargets());
        applyDamage(defenderActive, resolution.defenderDamage());
        applyDamage(attackerActive, resolution.additionalAttackerDamage());
        eventPublisher.publish(new AttackResolvedEvent(
                attacker, resolution.defenderDamage(), resolution.additionalAttackerDamage()));

        KnockoutOutcome outcome = knockoutResolver.resolve(state);
        publishKnockouts(state, outcome);
        // #407 — si alguien quedó sin Activo y con banca, pausamos el flujo en
        // AWAIT_REPLACEMENT hasta que el jugador KO'd promueva. El engine, al
        // ver el cambio de fase, NO cerrará el turno (eso lo hace el handler
        // de PromoteAction una vez que pendingPromotions drena).
        if (!outcome.awaitingActiveReplacement().isEmpty()) {
            state.setPendingPromotions(EnumSet.copyOf(outcome.awaitingActiveReplacement()));
            state.setCurrentPhase(TurnPhase.AWAIT_REPLACEMENT);
        }
        return ValidationResult.ok();
    }

    /** Adds the damage to the Pokémon as counters (each counter = 10 HP). */
    private static void applyDamage(CardInPlay pokemon, int hp) {
        if (pokemon == null || hp <= 0) {
            return;
        }
        pokemon.setDamageCounters(pokemon.getDamageCounters() + hp / HP_PER_COUNTER);
    }

    private void publishKnockouts(GameState state, KnockoutOutcome outcome) {
        for (KnockoutEvent ko : outcome.knockouts()) {
            eventPublisher.publish(new KnockedOutEvent(
                    ko.owner(), ko.pokemon(), ko.fromActive(),
                    outcome.isAwaitingReplacement(ko.owner())));
            if (ko.prizeTaken()) {
                Player taker = ko.owner().opponent();
                eventPublisher.publish(new PrizeTakenEvent(taker, prizesRemaining(state, taker)));
            }
        }
    }

    private static int prizesRemaining(GameState state, Player player) {
        PlayerState side = state.getPlayers().get(player);
        return side == null ? 0 : side.getPrizeCards().size();
    }

    private static CardInPlay activePokemon(GameState state, Player player) {
        PlayerState side = state.getPlayers().get(player);
        return side == null ? null : side.getActivePokemon();
    }
}
