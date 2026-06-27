package ar.edu.utn.frc.tup.piii.mappers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import ar.edu.utn.frc.tup.piii.dtos.matches.ws.MatchEventMessage;
import ar.edu.utn.frc.tup.piii.engine.event.AbilityUsedEvent;
import ar.edu.utn.frc.tup.piii.engine.event.AttackResolvedEvent;
import ar.edu.utn.frc.tup.piii.engine.event.CardDrawnEvent;
import ar.edu.utn.frc.tup.piii.engine.event.ConditionAppliedEvent;
import ar.edu.utn.frc.tup.piii.engine.event.EffectDamageEvent;
import ar.edu.utn.frc.tup.piii.engine.event.EnergyAttachedEvent;
import ar.edu.utn.frc.tup.piii.engine.event.KnockedOutEvent;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEvent;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEventType;
import ar.edu.utn.frc.tup.piii.engine.event.MulliganDeclaredEvent;
import ar.edu.utn.frc.tup.piii.engine.event.PrizeTakenEvent;
import ar.edu.utn.frc.tup.piii.engine.event.SuddenDeathRoundStartEvent;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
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
    @DisplayName("AbilityUsed -> actor, source card and ability name")
    void abilityUsed_mapsPublicPayload() {
        MatchEventMessage message = mapper.toMessage(
                new AbilityUsedEvent(Player.ONE, "Delphox", "Mystical Fire"));

        assertThat(message.type()).isEqualTo("ABILITY_USED");
        assertThat(message.player()).isEqualTo("ONE");
        assertThat(message.sourceCardName()).isEqualTo("Delphox");
        assertThat(message.abilityName()).isEqualTo("Mystical Fire");
        assertThat(message.cardsDrawn()).isNull();
    }


    @Test
    @DisplayName("EnergyAttached maps actor, Energy card and target Pokemon")
    void energyAttached_mapsPublicPayload() {
        Card energy = mock(Card.class);
        when(energy.getId()).thenReturn("xy1-131");
        when(energy.getName()).thenReturn("Rainbow Energy");
        Card target = mock(Card.class);
        when(target.getName()).thenReturn("Pikachu");

        MatchEventMessage message = mapper.toMessage(new EnergyAttachedEvent(Player.ONE, energy, target));

        assertThat(message.type()).isEqualTo("ENERGY_ATTACHED");
        assertThat(message.player()).isEqualTo("ONE");
        assertThat(message.cardId()).isEqualTo("xy1-131");
        assertThat(message.cardName()).isEqualTo("Rainbow Energy");
        assertThat(message.targetCardName()).isEqualTo("Pikachu");
    }

    @Test
    @DisplayName("EffectDamage maps owner, damaged Pokemon, HP damage and source")
    void effectDamage_mapsPublicPayload() {
        Card target = mock(Card.class);
        when(target.getName()).thenReturn("Pikachu");

        MatchEventMessage message =
                mapper.toMessage(new EffectDamageEvent(Player.ONE, target, 10, "Rainbow Energy"));

        assertThat(message.type()).isEqualTo("EFFECT_DAMAGE");
        assertThat(message.player()).isEqualTo("ONE");
        assertThat(message.damagedCardName()).isEqualTo("Pikachu");
        assertThat(message.damage()).isEqualTo(10);
        assertThat(message.damageSourceName()).isEqualTo("Rainbow Energy");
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

    @Test
    @DisplayName("SuddenDeathRoundStart → tipo y número de ronda")
    void toMessage_suddenDeathRoundStart_hasTypeAndRoundNumber() {
        MatchEventMessage msg = mapper.toMessage(new SuddenDeathRoundStartEvent(2));
        assertThat(msg.type()).isEqualTo("SUDDEN_DEATH_ROUND_START");
        assertThat(msg.roundNumber()).isEqualTo(2);
    }
}
