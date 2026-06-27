package ar.edu.utn.frc.tup.piii.engine.effect;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.event.HealedEvent;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEvent;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEventListener;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class HealEffectTest {

    private static final Card SKITTY = Card.builder().id("xy1-104").name("Skitty").hp(60).build();
    private static final Card BENCHED = Card.builder().id("xy1-x").name("Benched").hp(80).build();

    @Test
    @DisplayName("OWN_ACTIVE: cura solo al activo del atacante; el resto queda intacto")
    void ownActive_healsOnlyAttacker() {
        CardInPlay attacker = damaged(SKITTY, 4);   // 40 HP de daño
        CardInPlay benched = damaged(BENCHED, 2);
        RecordingPublisher events = new RecordingPublisher();
        AttackContext ctx = context(Player.ONE, attacker, List.of(benched));

        new HealEffect(events, Target.OWN_ACTIVE, 20).applyPostDamage(ctx);

        assertThat(attacker.getDamageCounters()).isEqualTo(2);  // 40 - 20 HP = 2 counters
        assertThat(benched.getDamageCounters()).isEqualTo(2);   // sin cambios
        assertThat(events.healed).containsExactly(new HealedEvent(Player.ONE, SKITTY, 20));
    }

    @Test
    @DisplayName("OWN_BENCH: cura solo los Pokémon de la banca")
    void ownBench_healsOnlyBench() {
        CardInPlay attacker = damaged(SKITTY, 3);
        CardInPlay b1 = damaged(BENCHED, 2);
        CardInPlay b2 = damaged(BENCHED, 4);
        RecordingPublisher events = new RecordingPublisher();
        AttackContext ctx = context(Player.TWO, attacker, List.of(b1, b2));

        new HealEffect(events, Target.OWN_BENCH, 10).applyPostDamage(ctx);

        assertThat(attacker.getDamageCounters()).isEqualTo(3);  // sin cambios
        assertThat(b1.getDamageCounters()).isEqualTo(1);
        assertThat(b2.getDamageCounters()).isEqualTo(3);
        assertThat(events.healed).containsExactly(
                new HealedEvent(Player.TWO, BENCHED, 10),
                new HealedEvent(Player.TWO, BENCHED, 10));
    }

    @Test
    @DisplayName("OWN_ALL (caso Skitty 'Heal Bell'): cura el activo y toda la banca")
    void ownAll_healsActiveAndBench_skittyCase() {
        CardInPlay attacker = damaged(SKITTY, 2);  // 20 HP de daño
        CardInPlay b1 = damaged(BENCHED, 3);
        CardInPlay b2 = damaged(BENCHED, 1);
        RecordingPublisher events = new RecordingPublisher();
        AttackContext ctx = context(Player.ONE, attacker, List.of(b1, b2));

        new HealEffect(events, Target.OWN_ALL, 10).applyPostDamage(ctx);  // Heal Bell cura 10

        assertThat(attacker.getDamageCounters()).isEqualTo(1);
        assertThat(b1.getDamageCounters()).isEqualTo(2);
        assertThat(b2.getDamageCounters()).isZero();
        assertThat(events.healed).hasSize(3);
    }

    @Test
    @DisplayName("Si la cura excede el daño, los contadores se clampean en 0")
    void overHeal_clampsAtZero() {
        CardInPlay attacker = damaged(SKITTY, 1);  // 10 HP de daño
        RecordingPublisher events = new RecordingPublisher();
        AttackContext ctx = context(Player.ONE, attacker, List.of());

        new HealEffect(events, Target.OWN_ACTIVE, 100).applyPostDamage(ctx);

        assertThat(attacker.getDamageCounters()).isZero();
        assertThat(events.healed).containsExactly(new HealedEvent(Player.ONE, SKITTY, 10));
    }

    @Test
    @DisplayName("Pokémon ya en HP máximo no emiten evento ni se mutan")
    void undamaged_emitsNoEvent() {
        CardInPlay healthy = damaged(SKITTY, 0);
        CardInPlay bDamaged = damaged(BENCHED, 2);
        RecordingPublisher events = new RecordingPublisher();
        AttackContext ctx = context(Player.ONE, healthy, List.of(bDamaged));

        new HealEffect(events, Target.OWN_ALL, 10).applyPostDamage(ctx);

        assertThat(healthy.getDamageCounters()).isZero();
        assertThat(bDamaged.getDamageCounters()).isEqualTo(1);
        assertThat(events.healed).containsExactly(new HealedEvent(Player.ONE, BENCHED, 10));
    }

    @Test
    @DisplayName("Targets ajenos al dominio Heal explotan con IllegalArgumentException")
    void rejectsNonHealTarget() {
        RecordingPublisher events = new RecordingPublisher();
        AttackContext ctx = context(Player.ONE, damaged(SKITTY, 1), List.of());

        assertThatThrownBy(() ->
                new HealEffect(events, Target.DEFENDER, 10).applyPostDamage(ctx))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("DEFENDER");
    }

    @Test
    @DisplayName("applySelections y applyCancelModifiers son no-op para esta leaf")
    void otherHooks_areNoOp() {
        RecordingPublisher events = new RecordingPublisher();
        CardInPlay attacker = damaged(SKITTY, 3);
        AttackContext ctx = context(Player.ONE, attacker, List.of());
        HealEffect effect = new HealEffect(events, Target.OWN_ACTIVE, 10);

        effect.applySelections(ctx);
        effect.applyCancelModifiers(ctx);

        assertThat(attacker.getDamageCounters()).isEqualTo(3);
        assertThat(events.healed).isEmpty();
    }

    private static CardInPlay damaged(Card card, int counters) {
        return CardInPlay.builder().card(card).damageCounters(counters).build();
    }

    private static AttackContext context(Player owner, CardInPlay attacker, List<CardInPlay> bench) {
        return AttackContext.builder()
                .attacker(attacker)
                .defender(CardInPlay.builder().build())
                .attackerOwner(owner)
                .attackerBench(bench)
                .build();
    }

    private static final class RecordingPublisher implements MatchEventPublisher {
        private final List<HealedEvent> healed = new ArrayList<>();

        @Override
        public void register(MatchEventListener listener) {
            // not exercised in unit tests
        }

        @Override
        public void publish(MatchEvent event) {
            if (event instanceof HealedEvent heal) {
                healed.add(heal);
            }
        }
    }
}
