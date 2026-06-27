package ar.edu.utn.frc.tup.piii.engine.effect;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.effect.DamageCondition.PerDamageCounter;
import ar.edu.utn.frc.tup.piii.engine.effect.DamageCondition.PerDistinctBasicEnergyType;
import ar.edu.utn.frc.tup.piii.engine.effect.DamageCondition.PerEnergyAttached;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.ElementType;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Per-unit ("for each") {@link DamageCondition} cases (#466): the bonus is
 * counted once per matching unit, so {@code unitsIn} is the count itself and
 * {@code matches} is true only when that count is positive.
 */
class PerUnitDamageConditionTest {

    // --- PerEnergyAttached -----------------------------------------------

    @Test
    @DisplayName("PerEnergyAttached — cuenta solo las energías del tipo pedido")
    void perEnergyAttached_countsOnlyMatchingEnergies() {
        DamageCondition condition = new PerEnergyAttached(Target.ATTACKER, ElementType.FIRE);
        AttackContext ctx = AttackContext.builder()
                .attacker(pokemonWithEnergies(
                        ElementType.FIRE, ElementType.FIRE, ElementType.WATER))
                .build();

        assertThat(condition.unitsIn(ctx)).isEqualTo(2);
        assertThat(condition.matches(ctx)).isTrue();
    }

    @Test
    @DisplayName("PerEnergyAttached — sin energías del tipo: units 0 y no matchea")
    void perEnergyAttached_noMatchingEnergiesYieldsZero() {
        DamageCondition condition = new PerEnergyAttached(Target.ATTACKER, ElementType.FIRE);
        AttackContext ctx = AttackContext.builder()
                .attacker(pokemonWithEnergies(ElementType.WATER))
                .build();

        assertThat(condition.unitsIn(ctx)).isZero();
        assertThat(condition.matches(ctx)).isFalse();
    }

    @Test
    @DisplayName("PerEnergyAttached — target que no es activo es inválido")
    void perEnergyAttached_rejectsNonActiveTarget() {
        assertThatThrownBy(() -> new PerEnergyAttached(Target.OWN_BENCH, ElementType.FIRE))
                .isInstanceOf(IllegalArgumentException.class);
    }

    // --- PerDamageCounter -------------------------------------------------

    @Test
    @DisplayName("PerDamageCounter — units = damage counters del target")
    void perDamageCounter_countsDamageCounters() {
        DamageCondition condition = new PerDamageCounter(Target.DEFENDER);
        AttackContext ctx = AttackContext.builder()
                .defender(CardInPlay.builder().damageCounters(4).build())
                .build();

        assertThat(condition.unitsIn(ctx)).isEqualTo(4);
        assertThat(condition.matches(ctx)).isTrue();
    }

    @Test
    @DisplayName("PerDamageCounter — sin daño: units 0 y no matchea")
    void perDamageCounter_noDamageYieldsZero() {
        DamageCondition condition = new PerDamageCounter(Target.DEFENDER);
        AttackContext ctx = AttackContext.builder()
                .defender(CardInPlay.builder().damageCounters(0).build())
                .build();

        assertThat(condition.unitsIn(ctx)).isZero();
        assertThat(condition.matches(ctx)).isFalse();
    }

    // --- PerDistinctBasicEnergyType --------------------------------------

    @Test
    @DisplayName("PerDistinctBasicEnergyType — cuenta tipos distintos, no energías repetidas")
    void perDistinctBasicEnergyType_countsDistinctTypes() {
        DamageCondition condition = new PerDistinctBasicEnergyType(Target.ATTACKER);
        AttackContext ctx = AttackContext.builder()
                .attacker(pokemonWithEnergies(
                        ElementType.FIRE, ElementType.FIRE, ElementType.WATER, ElementType.GRASS))
                .build();

        // FIRE, WATER, GRASS = 3 tipos distintos (los 2 FIRE cuentan una vez)
        assertThat(condition.unitsIn(ctx)).isEqualTo(3);
        assertThat(condition.matches(ctx)).isTrue();
    }

    @Test
    @DisplayName("PerDistinctBasicEnergyType — sin energías: units 0 y no matchea")
    void perDistinctBasicEnergyType_noEnergiesYieldsZero() {
        DamageCondition condition = new PerDistinctBasicEnergyType(Target.ATTACKER);
        AttackContext ctx = AttackContext.builder()
                .attacker(pokemonWithEnergies())
                .build();

        assertThat(condition.unitsIn(ctx)).isZero();
        assertThat(condition.matches(ctx)).isFalse();
    }

    // --- helpers ----------------------------------------------------------

    private static CardInPlay pokemonWithEnergies(ElementType... types) {
        List<Card> energies = new ArrayList<>();
        for (ElementType type : types) {
            energies.add(Card.builder().elementType(type).build());
        }
        return CardInPlay.builder().attachedEnergies(energies).build();
    }
}
