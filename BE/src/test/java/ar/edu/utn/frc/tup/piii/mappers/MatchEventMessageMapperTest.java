package ar.edu.utn.frc.tup.piii.mappers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import ar.edu.utn.frc.tup.piii.dtos.matches.ws.MatchEventMessage;
import ar.edu.utn.frc.tup.piii.engine.event.AttackResolvedEvent;
import ar.edu.utn.frc.tup.piii.engine.event.CardsDiscardedFromDeckEvent;
import ar.edu.utn.frc.tup.piii.engine.event.CardDrawnEvent;
import ar.edu.utn.frc.tup.piii.engine.event.BenchDamagedEvent;
import ar.edu.utn.frc.tup.piii.engine.event.ConditionAppliedEvent;
import ar.edu.utn.frc.tup.piii.engine.event.ConditionsRemovedEvent;
import ar.edu.utn.frc.tup.piii.engine.event.DamageCountersMovedEvent;
import ar.edu.utn.frc.tup.piii.engine.event.EnergyAttachedByEffectEvent;
import ar.edu.utn.frc.tup.piii.engine.event.EnergyMovedEvent;
import ar.edu.utn.frc.tup.piii.engine.event.EnergyDiscardedEvent;
import ar.edu.utn.frc.tup.piii.engine.event.HandShuffledIntoDeckEvent;
import ar.edu.utn.frc.tup.piii.engine.event.KnockedOutEvent;
import ar.edu.utn.frc.tup.piii.engine.event.RecoilAppliedEvent;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEvent;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEventType;
import ar.edu.utn.frc.tup.piii.engine.event.MulliganDeclaredEvent;
import ar.edu.utn.frc.tup.piii.engine.event.PrizeTakenEvent;
import ar.edu.utn.frc.tup.piii.engine.event.ToolDiscardedEvent;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.ElementType;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.model.status.StatusCondition;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class MatchEventMessageMapperTest {

    private final MatchEventMessageMapper mapper = new MatchEventMessageMapper();

    @Test
    @DisplayName("AttackResolved → tipo, atacante y daños; sin campos de otros eventos")
    void attackResolved_mapsDamageAndAttacker() {
        MatchEventMessage message = mapper.toMessage(new AttackResolvedEvent(Player.ONE, 30, 10));

        assertThat(message.type()).isEqualTo("ATTACK_RESOLVED");
        assertThat(message.player()).isEqualTo("ONE");
        assertThat(message.defenderDamage()).isEqualTo(30);
        assertThat(message.attackerSelfDamage()).isEqualTo(10);
        assertThat(message.prizesRemaining()).isNull();
        assertThat(message.knockedOutCardId()).isNull();
    }

    @Test
    @DisplayName("KnockedOut → dueño, carta KO (id+nombre) y flags")
    void knockedOut_mapsCardAndFlags() {
        Card pokemon = mock(Card.class);
        when(pokemon.getId()).thenReturn("xy1-1");
        when(pokemon.getName()).thenReturn("Pikachu");

        MatchEventMessage message = mapper.toMessage(new KnockedOutEvent(Player.TWO, pokemon, true, false));

        assertThat(message.type()).isEqualTo("KNOCKOUT");
        assertThat(message.player()).isEqualTo("TWO");
        assertThat(message.knockedOutCardId()).isEqualTo("xy1-1");
        assertThat(message.knockedOutCardName()).isEqualTo("Pikachu");
        assertThat(message.fromActive()).isTrue();
        assertThat(message.awaitingReplacement()).isFalse();
    }

    @Test
    @DisplayName("PrizeTaken → quién tomó premio y cuántos le quedan")
    void prizeTaken_mapsRemaining() {
        MatchEventMessage message = mapper.toMessage(new PrizeTakenEvent(Player.ONE, 4));

        assertThat(message.type()).isEqualTo("PRIZE_TAKEN");
        assertThat(message.player()).isEqualTo("ONE");
        assertThat(message.prizesRemaining()).isEqualTo(4);
    }

    @Test
    @DisplayName("ConditionApplied â†’ jugador objetivo y condiciÃ³n")
    void conditionApplied_mapsTargetAndCondition() {
        for (StatusCondition condition : StatusCondition.values()) {
            MatchEventMessage message =
                    mapper.toMessage(new ConditionAppliedEvent(Player.TWO, condition));

            assertThat(message.type()).isEqualTo("CONDITION_APPLIED");
            assertThat(message.player()).isEqualTo("TWO");
            assertThat(message.condition()).isEqualTo(condition.name());
        }
    }

    @Test
    @DisplayName("CardDrawn → quién robó y cuántas cartas; sin campos de otros eventos")
    void cardDrawn_mapsAttackerAndCount() {
        MatchEventMessage message = mapper.toMessage(new CardDrawnEvent(Player.ONE, 2));

        assertThat(message.type()).isEqualTo("CARD_DRAWN");
        assertThat(message.player()).isEqualTo("ONE");
        assertThat(message.cardsDrawn()).isEqualTo(2);
        assertThat(message.condition()).isNull();
        assertThat(message.defenderDamage()).isNull();
    }

    @Test
    @DisplayName("BenchDamaged → atacante, targetCardName y amount")
    void benchDamaged_mapsAttackerTargetAndAmount() {
        Card hit = Card.builder().id("xy1-2").name("Bulbasaur").build();
        MatchEventMessage message = mapper.toMessage(new BenchDamagedEvent(Player.ONE, hit, 30));

        assertThat(message.type()).isEqualTo("BENCH_DAMAGED");
        assertThat(message.player()).isEqualTo("ONE");
        assertThat(message.targetCardName()).isEqualTo("Bulbasaur");
        assertThat(message.amount()).isEqualTo(30);
    }

    @Test
    @DisplayName("RecoilApplied → atacante, attackerCardName y amount")
    void recoilApplied_mapsAttackerSelfAndAmount() {
        Card attacker = Card.builder().id("xy1-x").name("Pikachu").build();
        MatchEventMessage message = mapper.toMessage(new RecoilAppliedEvent(Player.TWO, attacker, 10));

        assertThat(message.type()).isEqualTo("RECOIL_APPLIED");
        assertThat(message.player()).isEqualTo("TWO");
        assertThat(message.targetCardName()).isEqualTo("Pikachu");
        assertThat(message.amount()).isEqualTo(10);
    }

    @Test
    @DisplayName("DamageCountersMoved → atacante, from, to y count")
    void damageCountersMoved_mapsSourceDestinationAndCount() {
        Card from = Card.builder().id("xy1-x").name("Gengar").build();
        Card to = Card.builder().id("xy1-y").name("Aegislash").build();
        MatchEventMessage message = mapper.toMessage(new DamageCountersMovedEvent(Player.ONE, from, to, 2));

        assertThat(message.type()).isEqualTo("DAMAGE_COUNTERS_MOVED");
        assertThat(message.player()).isEqualTo("ONE");
        assertThat(message.fromCardName()).isEqualTo("Gengar");
        assertThat(message.toCardName()).isEqualTo("Aegislash");
        assertThat(message.count()).isEqualTo(2);
    }

    @Test
    @DisplayName("EnergyAttachedByEffect → jugador, target, tipo y source/destination")
    void energyAttachedByEffect_mapsAllFields() {
        Card target = Card.builder().id("xy1-25").name("Pikachu").build();
        MatchEventMessage message = mapper.toMessage(
                new EnergyAttachedByEffectEvent(Player.ONE, target, "WATER", "DISCARD", "SELECTED"));

        assertThat(message.type()).isEqualTo("ENERGY_ATTACHED_BY_EFFECT");
        assertThat(message.player()).isEqualTo("ONE");
        assertThat(message.targetCardName()).isEqualTo("Pikachu");
        assertThat(message.energyType()).isEqualTo("WATER");
        assertThat(message.source()).isEqualTo("DISCARD");
        assertThat(message.destination()).isEqualTo("SELECTED");
    }

    @Test
    @DisplayName("EnergyMoved → jugador, from, to y tipo")
    void energyMoved_mapsAllFields() {
        Card from = Card.builder().id("xy1-1").name("Pidgeotto").build();
        Card to = Card.builder().id("xy1-2").name("Pidgeot").build();
        MatchEventMessage message = mapper.toMessage(new EnergyMovedEvent(Player.TWO, from, to, "FIRE"));

        assertThat(message.type()).isEqualTo("ENERGY_MOVED");
        assertThat(message.player()).isEqualTo("TWO");
        assertThat(message.fromCardName()).isEqualTo("Pidgeotto");
        assertThat(message.toCardName()).isEqualTo("Pidgeot");
        assertThat(message.energyType()).isEqualTo("FIRE");
    }

    @Test
    @DisplayName("ToolDiscarded → jugador, target y cardName")
    void toolDiscarded_mapsAllFields() {
        Card target = Card.builder().id("xy1-3").name("Bulbasaur").build();
        MatchEventMessage message = mapper.toMessage(new ToolDiscardedEvent(Player.ONE, target, "Muscle Band"));

        assertThat(message.type()).isEqualTo("TOOL_DISCARDED");
        assertThat(message.player()).isEqualTo("ONE");
        assertThat(message.targetCardName()).isEqualTo("Bulbasaur");
        assertThat(message.cardName()).isEqualTo("Muscle Band");
    }

    @Test
    @DisplayName("CardsDiscardedFromDeck → jugador y count")
    void cardsDiscardedFromDeck_mapsAllFields() {
        MatchEventMessage message = mapper.toMessage(new CardsDiscardedFromDeckEvent(Player.TWO, 3));

        assertThat(message.type()).isEqualTo("CARDS_DISCARDED_FROM_DECK");
        assertThat(message.player()).isEqualTo("TWO");
        assertThat(message.count()).isEqualTo(3);
    }

    @Test
    @DisplayName("ConditionsRemoved → jugador, target y removedConditions")
    void conditionsRemoved_mapsAllFields() {
        Card target = Card.builder().id("xy1-4").name("Skitty").build();
        MatchEventMessage message = mapper.toMessage(
                new ConditionsRemovedEvent(Player.ONE, target, List.of("QUEMADO", "ENVENENADO")));

        assertThat(message.type()).isEqualTo("CONDITIONS_REMOVED");
        assertThat(message.player()).isEqualTo("ONE");
        assertThat(message.targetCardName()).isEqualTo("Skitty");
        assertThat(message.removedConditions()).containsExactly("QUEMADO", "ENVENENADO");
    }

    @Test
    @DisplayName("HandShuffledIntoDeck → jugador y cardsAffected")
    void handShuffledIntoDeck_mapsAllFields() {
        MatchEventMessage message = mapper.toMessage(new HandShuffledIntoDeckEvent(Player.TWO, 5));

        assertThat(message.type()).isEqualTo("HAND_SHUFFLED_INTO_DECK");
        assertThat(message.player()).isEqualTo("TWO");
        assertThat(message.cardsAffected()).isEqualTo(5);
    }

    @Test
    @DisplayName("EnergyDiscarded → quién perdió la energía y su elementType")
    void energyDiscarded_mapsOwnerAndEnergyType() {
        Card energy = Card.builder().id("xy1-energy-fire").elementType(ElementType.FIRE).build();
        MatchEventMessage message = mapper.toMessage(new EnergyDiscardedEvent(Player.TWO, energy));

        assertThat(message.type()).isEqualTo("ENERGY_DISCARDED");
        assertThat(message.player()).isEqualTo("TWO");
        assertThat(message.energyType()).isEqualTo("FIRE");
        assertThat(message.defenderDamage()).isNull();
    }

    @Test
    @DisplayName("EnergyDiscarded sin elementType → energyType null en el wire")
    void energyDiscarded_nullElementType_mapsAsNull() {
        Card energy = Card.builder().id("xy1-energy-special").elementType(null).build();
        MatchEventMessage message = mapper.toMessage(new EnergyDiscardedEvent(Player.ONE, energy));

        assertThat(message.type()).isEqualTo("ENERGY_DISCARDED");
        assertThat(message.player()).isEqualTo("ONE");
        assertThat(message.energyType()).isNull();
    }

    @Test
    @DisplayName("MulliganDeclared → quién y la mano revelada (ids)")
    void mulliganDeclared_mapsPlayerAndRevealedHand() {
        MatchEventMessage message =
                mapper.toMessage(new MulliganDeclaredEvent(Player.TWO, List.of("xy1-1", "xy1-2")));

        assertThat(message.type()).isEqualTo("MULLIGAN_DECLARED");
        assertThat(message.player()).isEqualTo("TWO");
        assertThat(message.revealedHand()).containsExactly("xy1-1", "xy1-2");
        assertThat(message.cardsDrawn()).isNull();
    }

    @Test
    @DisplayName("evento sin payload mapeado → solo el tipo, resto null")
    void unknownEvent_mapsTypeOnly() {
        MatchEvent typeOnly = () -> MatchEventType.TURN_STARTED;

        MatchEventMessage message = mapper.toMessage(typeOnly);

        assertThat(message.type()).isEqualTo("TURN_STARTED");
        assertThat(message.player()).isNull();
        assertThat(message.defenderDamage()).isNull();
    }
}
