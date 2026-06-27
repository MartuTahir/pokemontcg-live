package ar.edu.utn.frc.tup.piii.mappers;

import ar.edu.utn.frc.tup.piii.dtos.matches.ws.MatchEventMessage;
import ar.edu.utn.frc.tup.piii.engine.event.AbilityUsedEvent;
import ar.edu.utn.frc.tup.piii.engine.event.AttackResolvedEvent;
import ar.edu.utn.frc.tup.piii.engine.event.CardDrawnEvent;
import ar.edu.utn.frc.tup.piii.engine.event.ChooseStarterQuestionEvent;
import ar.edu.utn.frc.tup.piii.engine.event.CoinFlipQuestionEvent;
import ar.edu.utn.frc.tup.piii.engine.event.ConditionAppliedEvent;
import ar.edu.utn.frc.tup.piii.engine.event.EffectDamageEvent;
import ar.edu.utn.frc.tup.piii.engine.event.EnergyAttachedEvent;
import ar.edu.utn.frc.tup.piii.engine.event.HealedEvent;
import ar.edu.utn.frc.tup.piii.engine.event.KnockedOutEvent;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEvent;
import ar.edu.utn.frc.tup.piii.engine.event.MatchFinishedEvent;
import ar.edu.utn.frc.tup.piii.engine.event.MulliganBonusDrawnEvent;
import ar.edu.utn.frc.tup.piii.engine.event.MulliganDeclaredEvent;
import ar.edu.utn.frc.tup.piii.engine.event.PlayCardEvent;
import ar.edu.utn.frc.tup.piii.engine.event.PrizeTakenEvent;
import ar.edu.utn.frc.tup.piii.engine.event.SuddenDeathRoundStartEvent;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import org.springframework.stereotype.Component;

/**
 * Maps an engine {@link MatchEvent} to its public {@link MatchEventMessage}
 * (#218). Only public payload is copied; nothing here reveals a hand or a
 * face-down prize. An unknown event type degrades to a type-only message, so a
 * future engine event can never break the narration.
 */
@Component
public class MatchEventMessageMapper {

    public MatchEventMessage toMessage(MatchEvent event) {
        MatchEventMessage.MatchEventMessageBuilder message =
                MatchEventMessage.builder().type(event.type().name());

        if (event instanceof CoinFlipQuestionEvent q) {
            return message.player(wire(q.chooser())).build();
        }
        if (event instanceof ChooseStarterQuestionEvent q) {
            return message.player(wire(q.winner())).build();
        }
        if (event instanceof AttackResolvedEvent attack) {
            return message
                    .player(wire(attack.attacker()))
                    .defenderDamage(attack.defenderDamage())
                    .attackerSelfDamage(attack.attackerSelfDamage())
                    .build();
        }
        if (event instanceof ConditionAppliedEvent condition) {
            return message
                    .player(wire(condition.target()))
                    .condition(condition.condition().name())
                    .build();
        }
        if (event instanceof CardDrawnEvent draw) {
            return message
                    .player(wire(draw.attacker()))
                    .cardsDrawn(draw.cardsDrawn())
                    .build();
        }
        if (event instanceof AbilityUsedEvent ability) {
            return message
                    .player(wire(ability.actor()))
                    .sourceCardName(ability.sourceCardName())
                    .abilityName(ability.abilityName())
                    .build();
        }        if (event instanceof HealedEvent heal) {
            Card pokemon = heal.pokemon();
            return message
                    .player(wire(heal.owner()))
                    .healedCardName(pokemon == null ? null : pokemon.getName())
                    .healed(heal.hpHealed())
                    .build();
        }
        if (event instanceof KnockedOutEvent knockout) {
            Card pokemon = knockout.pokemon();
            return message
                    .player(wire(knockout.owner()))
                    .knockedOutCardId(pokemon == null ? null : pokemon.getId())
                    .knockedOutCardName(pokemon == null ? null : pokemon.getName())
                    .fromActive(knockout.fromActive())
                    .awaitingReplacement(knockout.awaitingReplacement())
                    .build();
        }
        if (event instanceof PrizeTakenEvent prize) {
            return message
                    .player(wire(prize.taker()))
                    .prizesRemaining(prize.prizesRemaining())
                    .build();
        }
        if (event instanceof MulliganBonusDrawnEvent bonus) {
            return message
                    .player(wire(bonus.player()))
                    .cardsDrawn(bonus.cardsDrawn())
                    .build();
        }
        if (event instanceof MulliganDeclaredEvent mulligan) {
            return message
                    .player(wire(mulligan.player()))
                    .revealedHand(mulligan.revealedHand())
                    .build();
        }
        if (event instanceof PlayCardEvent play) {
            return message
                    .player(wire(play.actor()))
                    .cardId(play.cardId())
                    .cardName(play.cardName())
                    .targetCardName(play.targetCardName())
                    .build();
        }
        if (event instanceof EnergyAttachedEvent attached) {
            Card energy = attached.energy();
            Card target = attached.target();
            return message
                    .player(wire(attached.actor()))
                    .cardId(energy == null ? null : energy.getId())
                    .cardName(energy == null ? null : energy.getName())
                    .targetCardName(target == null ? null : target.getName())
                    .build();
        }
        if (event instanceof EffectDamageEvent damage) {
            Card pokemon = damage.pokemon();
            return message
                    .player(wire(damage.owner()))
                    .damagedCardName(pokemon == null ? null : pokemon.getName())
                    .damage(damage.hpDamage())
                    .damageSourceName(damage.sourceName())
                    .build();
        }
        if (event instanceof MatchFinishedEvent finished) {
            return message
                    .winner(wire(finished.winner()))
                    .endReason(finished.reason() == null ? null : finished.reason().name())
                    .build();
        }
        if (event instanceof SuddenDeathRoundStartEvent suddenDeath) {
            return message.roundNumber(suddenDeath.roundNumber()).build();
        }
        return message.build();
    }

    /** Engine {@code Player} enum to its public wire name ({@code "ONE"}/{@code "TWO"}). */
    private static String wire(Player player) {
        return player == null ? null : player.name();
    }
}
