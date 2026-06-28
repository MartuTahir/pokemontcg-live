package ar.edu.utn.frc.tup.piii.mappers;

import ar.edu.utn.frc.tup.piii.dtos.matches.ws.MatchEventMessage;
import ar.edu.utn.frc.tup.piii.engine.event.AbilityUsedEvent;
import ar.edu.utn.frc.tup.piii.engine.event.CardsDiscardedFromDeckEvent;
import ar.edu.utn.frc.tup.piii.engine.event.CoinFlipForEffectEvent;
import ar.edu.utn.frc.tup.piii.engine.event.CoinFlipResolvedEvent;
import ar.edu.utn.frc.tup.piii.engine.event.AttackResolvedEvent;
import ar.edu.utn.frc.tup.piii.engine.event.ConditionsRemovedEvent;
import ar.edu.utn.frc.tup.piii.engine.event.BenchDamagedEvent;
import ar.edu.utn.frc.tup.piii.engine.event.DeckSearchResolvedEvent;
import ar.edu.utn.frc.tup.piii.engine.event.CardDrawnEvent;
import ar.edu.utn.frc.tup.piii.engine.event.DamageCountersMovedEvent;
import ar.edu.utn.frc.tup.piii.engine.event.ChooseStarterQuestionEvent;
import ar.edu.utn.frc.tup.piii.engine.event.CoinFlipQuestionEvent;
import ar.edu.utn.frc.tup.piii.engine.event.ConditionAppliedEvent;
import ar.edu.utn.frc.tup.piii.engine.event.EffectDamageEvent;
import ar.edu.utn.frc.tup.piii.engine.event.EnergyAttachedByEffectEvent;
import ar.edu.utn.frc.tup.piii.engine.event.EnergyAttachedEvent;
import ar.edu.utn.frc.tup.piii.engine.event.EnergyDiscardedEvent;
import ar.edu.utn.frc.tup.piii.engine.event.EnergyMovedEvent;
import ar.edu.utn.frc.tup.piii.engine.event.HandShuffledIntoDeckEvent;
import ar.edu.utn.frc.tup.piii.engine.event.HealedEvent;
import ar.edu.utn.frc.tup.piii.engine.event.ForcedSwitchResolvedEvent;
import ar.edu.utn.frc.tup.piii.engine.event.KnockedOutEvent;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEvent;
import ar.edu.utn.frc.tup.piii.engine.event.MatchFinishedEvent;
import ar.edu.utn.frc.tup.piii.engine.event.ModifierExpiredEvent;
import ar.edu.utn.frc.tup.piii.engine.event.ModifierInstalledEvent;
import ar.edu.utn.frc.tup.piii.engine.event.RecoilAppliedEvent;
import ar.edu.utn.frc.tup.piii.engine.event.MulliganBonusDrawnEvent;
import ar.edu.utn.frc.tup.piii.engine.event.MulliganDeclaredEvent;
import ar.edu.utn.frc.tup.piii.engine.event.PlayCardEvent;
import ar.edu.utn.frc.tup.piii.engine.event.PrizeTakenEvent;
import ar.edu.utn.frc.tup.piii.engine.event.SuddenDeathRoundStartEvent;
import ar.edu.utn.frc.tup.piii.engine.event.WeaknessResistanceCancelledEvent;
import ar.edu.utn.frc.tup.piii.engine.event.ToolDiscardedEvent;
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
        if (event instanceof CoinFlipResolvedEvent resolved) {
            return message
                    .player(wire(resolved.startingPlayer()))
                    .flipResults(java.util.List.of(resolved.flipResult()))
                    .build();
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
        if (event instanceof BenchDamagedEvent bench) {
            Card target = bench.targetCard();
            return message
                    .player(wire(bench.attacker()))
                    .targetCardName(target == null ? null : target.getName())
                    .amount(bench.amount())
                    .build();
        }
        if (event instanceof RecoilAppliedEvent recoil) {
            Card attacker = recoil.attackerCard();
            return message
                    .player(wire(recoil.attacker()))
                    .targetCardName(attacker == null ? null : attacker.getName())
                    .amount(recoil.amount())
                    .build();
        }
        if (event instanceof DamageCountersMovedEvent move) {
            Card from = move.fromCard();
            Card to = move.toCard();
            return message
                    .player(wire(move.attacker()))
                    .fromCardName(from == null ? null : from.getName())
                    .toCardName(to == null ? null : to.getName())
                    .count(move.count())
                    .build();
        }
        if (event instanceof EnergyDiscardedEvent discard) {
            Card energy = discard.energyCard();
            return message
                    .player(wire(discard.owner()))
                    .energyType(energy == null || energy.getElementType() == null
                            ? null : energy.getElementType().name())
                    .build();
        }
        if (event instanceof EnergyAttachedByEffectEvent attach) {
            Card target = attach.targetCard();
            return message
                    .player(wire(attach.player()))
                    .targetCardName(target == null ? null : target.getName())
                    .energyType(attach.energyType())
                    .source(attach.source())
                    .destination(attach.destination())
                    .build();
        }
        if (event instanceof EnergyMovedEvent moved) {
            Card from = moved.fromCard();
            Card to = moved.toCard();
            return message
                    .player(wire(moved.player()))
                    .fromCardName(from == null ? null : from.getName())
                    .toCardName(to == null ? null : to.getName())
                    .energyType(moved.energyType())
                    .build();
        }
        if (event instanceof ToolDiscardedEvent tool) {
            Card target = tool.targetCard();
            return message
                    .player(wire(tool.player()))
                    .targetCardName(target == null ? null : target.getName())
                    .cardName(tool.toolName())
                    .build();
        }
        if (event instanceof CardsDiscardedFromDeckEvent disc) {
            return message
                    .player(wire(disc.player()))
                    .count(disc.count())
                    .build();
        }
        if (event instanceof ConditionsRemovedEvent removed) {
            Card target = removed.targetCard();
            return message
                    .player(wire(removed.player()))
                    .targetCardName(target == null ? null : target.getName())
                    .removedConditions(removed.removedConditions())
                    .build();
        }
        if (event instanceof HandShuffledIntoDeckEvent shuffled) {
            return message
                    .player(wire(shuffled.player()))
                    .cardsAffected(shuffled.cardsAffected())
                    .build();
        }
        if (event instanceof ModifierInstalledEvent installed) {
            Card target = installed.targetCard();
            return message
                    .player(wire(installed.player()))
                    .modifierTargetCardName(target == null ? null : target.getName())
                    .modifierType(installed.modifierType())
                    .turnsRemaining(installed.turnsRemaining())
                    .modifierAmount(installed.amount())
                    .attackName(installed.attackName())
                    .build();
        }
        if (event instanceof ModifierExpiredEvent expired) {
            Card target = expired.targetCard();
            return message
                    .player(wire(expired.player()))
                    .modifierTargetCardName(target == null ? null : target.getName())
                    .modifierType(expired.modifierType())
                    .build();
        }
        if (event instanceof WeaknessResistanceCancelledEvent cancelled) {
            Card defender = cancelled.defenderCard();
            return message
                    .player(wire(cancelled.player()))
                    .attackName(cancelled.attackName())
                    .modifierTargetCardName(defender == null ? null : defender.getName())
                    .weaknessCancelled(cancelled.weaknessCancelled())
                    .resistanceCancelled(cancelled.resistanceCancelled())
                    .allDefenderEffectsCancelled(cancelled.allDefenderEffectsCancelled())
                    .build();
        }
        if (event instanceof CoinFlipForEffectEvent flip) {
            return message
                    .player(wire(flip.player()))
                    .attackName(flip.attackName())
                    .flipResults(flip.flipResults())
                    .tally(flip.tally())
                    .build();
        }
        if (event instanceof ForcedSwitchResolvedEvent forced) {
            Card target = forced.newActiveCard();
            return message
                    .player(wire(forced.player()))
                    .defendingPlayer(wire(forced.defendingPlayer()))
                    .newActiveCardName(target == null ? null : target.getName())
                    .build();
        }
        if (event instanceof DeckSearchResolvedEvent search) {
            return message
                    .player(wire(search.player()))
                    .attackName(search.attackName())
                    .pickedCardNames(search.pickedCardNames())
                    .deckSearchDestination(search.destination())
                    .build();
        }
        if (event instanceof AbilityUsedEvent ability) {
            return message
                    .player(wire(ability.actor()))
                    .sourceCardName(ability.sourceCardName())
                    .abilityName(ability.abilityName())
                    .build();
        }
        if (event instanceof HealedEvent heal) {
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
