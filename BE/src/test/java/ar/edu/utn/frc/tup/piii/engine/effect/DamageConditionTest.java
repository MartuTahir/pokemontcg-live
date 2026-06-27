package ar.edu.utn.frc.tup.piii.engine.effect;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.effect.DamageCondition.Always;
import ar.edu.utn.frc.tup.piii.engine.effect.DamageCondition.IfBenchHas;
import ar.edu.utn.frc.tup.piii.engine.effect.DamageCondition.IfDefenderHasAnyDamageCounter;
import ar.edu.utn.frc.tup.piii.engine.effect.DamageCondition.IfDefenderHasAnyStatus;
import ar.edu.utn.frc.tup.piii.engine.effect.DamageCondition.IfDefenderHasStatus;
import ar.edu.utn.frc.tup.piii.engine.effect.DamageCondition.IfDefenderHasType;
import ar.edu.utn.frc.tup.piii.engine.effect.DamageCondition.IfDefenderIsEX;
import ar.edu.utn.frc.tup.piii.engine.effect.DamageCondition.IfHasAnyEnergyType;
import ar.edu.utn.frc.tup.piii.engine.effect.DamageCondition.IfOpponentLowPrizes;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.CardType;
import ar.edu.utn.frc.tup.piii.engine.model.card.ElementType;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import ar.edu.utn.frc.tup.piii.engine.model.status.StatusCondition;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Fixed-bonus {@link DamageCondition} cases (#466): each either applies (units
 * = 1) or does not. The "for each" cases are covered separately.
 */
class DamageConditionTest {

    // --- Always -----------------------------------------------------------

    @Test
    @DisplayName("Always — siempre matchea con 1 unidad, sin mirar el contexto")
    void always_matchesUnconditionally() {
        DamageCondition condition = new Always();
        AttackContext ctx = AttackContext.builder().build();

        assertThat(condition.matches(ctx)).isTrue();
        assertThat(condition.unitsIn(ctx)).isEqualTo(1);
    }

    // --- IfDefenderHasStatus ---------------------------------------------

    @Test
    @DisplayName("IfDefenderHasStatus — matchea cuando el defensor tiene esa condición, units 1")
    void ifDefenderHasStatus_matchesWhenDefenderHasTheCondition() {
        DamageCondition condition = new IfDefenderHasStatus(StatusCondition.DORMIDO);
        AttackContext ctx = contextWithDefenderConditions(StatusCondition.DORMIDO);

        assertThat(condition.matches(ctx)).isTrue();
        assertThat(condition.unitsIn(ctx)).isEqualTo(1);
    }

    @Test
    @DisplayName("IfDefenderHasStatus — no matchea con otra condición distinta")
    void ifDefenderHasStatus_doesNotMatchOnDifferentCondition() {
        DamageCondition condition = new IfDefenderHasStatus(StatusCondition.DORMIDO);
        AttackContext ctx = contextWithDefenderConditions(StatusCondition.ENVENENADO);

        assertThat(condition.matches(ctx)).isFalse();
    }

    @Test
    @DisplayName("IfDefenderHasStatus — status null es inválido")
    void ifDefenderHasStatus_rejectsNullStatus() {
        assertThatThrownBy(() -> new IfDefenderHasStatus(null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    // --- IfDefenderHasAnyStatus ------------------------------------------

    @Test
    @DisplayName("IfDefenderHasAnyStatus — matchea con cualquier condición presente")
    void ifDefenderHasAnyStatus_matchesWhenAnyConditionPresent() {
        DamageCondition condition = new IfDefenderHasAnyStatus();
        AttackContext ctx = contextWithDefenderConditions(StatusCondition.CONFUNDIDO);

        assertThat(condition.matches(ctx)).isTrue();
        assertThat(condition.unitsIn(ctx)).isEqualTo(1);
    }

    @Test
    @DisplayName("IfDefenderHasAnyStatus — no matchea si el defensor está sano")
    void ifDefenderHasAnyStatus_doesNotMatchWhenHealthy() {
        DamageCondition condition = new IfDefenderHasAnyStatus();
        AttackContext ctx = contextWithDefenderConditions();

        assertThat(condition.matches(ctx)).isFalse();
    }

    // --- IfHasAnyEnergyType ----------------------------------------------

    @Test
    @DisplayName("IfHasAnyEnergyType — matchea si el atacante tiene al menos 1 energía del tipo")
    void ifHasAnyEnergyType_matchesWhenAttackerHasEnergyOfType() {
        DamageCondition condition = new IfHasAnyEnergyType(Target.ATTACKER, ElementType.FIRE);
        AttackContext ctx = AttackContext.builder()
                .attacker(pokemonWithEnergies(ElementType.FIRE, ElementType.WATER))
                .build();

        assertThat(condition.matches(ctx)).isTrue();
        assertThat(condition.unitsIn(ctx)).isEqualTo(1);
    }

    @Test
    @DisplayName("IfHasAnyEnergyType — no matchea sin energía del tipo pedido")
    void ifHasAnyEnergyType_doesNotMatchWithoutEnergyOfType() {
        DamageCondition condition = new IfHasAnyEnergyType(Target.ATTACKER, ElementType.FIRE);
        AttackContext ctx = AttackContext.builder()
                .attacker(pokemonWithEnergies(ElementType.WATER))
                .build();

        assertThat(condition.matches(ctx)).isFalse();
    }

    @Test
    @DisplayName("IfHasAnyEnergyType — target que no es Pokémon activo es inválido")
    void ifHasAnyEnergyType_rejectsNonActiveTarget() {
        assertThatThrownBy(() -> new IfHasAnyEnergyType(Target.OWN_BENCH, ElementType.FIRE))
                .isInstanceOf(IllegalArgumentException.class);
    }

    // --- IfOpponentLowPrizes ----------------------------------------------

    @Test
    @DisplayName("IfOpponentLowPrizes — matchea cuando los prizes del rival están en el umbral")
    void ifOpponentLowPrizes_matchesAtThreshold() {
        DamageCondition condition = new IfOpponentLowPrizes(1);
        AttackContext ctx = AttackContext.builder()
                .defenderSide(playerWithPrizes(1))
                .build();

        assertThat(condition.matches(ctx)).isTrue();
        assertThat(condition.unitsIn(ctx)).isEqualTo(1);
    }

    @Test
    @DisplayName("IfOpponentLowPrizes — no matchea con más prizes que el umbral")
    void ifOpponentLowPrizes_doesNotMatchAboveThreshold() {
        DamageCondition condition = new IfOpponentLowPrizes(1);
        AttackContext ctx = AttackContext.builder()
                .defenderSide(playerWithPrizes(3))
                .build();

        assertThat(condition.matches(ctx)).isFalse();
    }

    @Test
    @DisplayName("IfOpponentLowPrizes — umbral negativo es inválido")
    void ifOpponentLowPrizes_rejectsNegativeThreshold() {
        assertThatThrownBy(() -> new IfOpponentLowPrizes(-1))
                .isInstanceOf(IllegalArgumentException.class);
    }

    // --- IfDefenderHasAnyDamageCounter -----------------------------------

    @Test
    @DisplayName("IfDefenderHasAnyDamageCounter — matchea si el defensor ya tiene daño")
    void ifDefenderHasAnyDamageCounter_matchesWhenDefenderHurt() {
        DamageCondition condition = new IfDefenderHasAnyDamageCounter();
        AttackContext ctx = AttackContext.builder()
                .defender(CardInPlay.builder().damageCounters(2).build())
                .build();

        assertThat(condition.matches(ctx)).isTrue();
        assertThat(condition.unitsIn(ctx)).isEqualTo(1);
    }

    @Test
    @DisplayName("IfDefenderHasAnyDamageCounter — no matchea con el defensor sano")
    void ifDefenderHasAnyDamageCounter_doesNotMatchWhenHealthy() {
        DamageCondition condition = new IfDefenderHasAnyDamageCounter();
        AttackContext ctx = AttackContext.builder()
                .defender(CardInPlay.builder().damageCounters(0).build())
                .build();

        assertThat(condition.matches(ctx)).isFalse();
    }

    // --- IfDefenderIsEX ---------------------------------------------------

    @Test
    @DisplayName("IfDefenderIsEX — matchea con Pokémon-EX y con Mega-EX")
    void ifDefenderIsEX_matchesExAndMega() {
        DamageCondition condition = new IfDefenderIsEX();

        assertThat(condition.matches(contextWithDefenderType(CardType.POKEMON_EX))).isTrue();
        assertThat(condition.matches(contextWithDefenderType(CardType.MEGA_EX))).isTrue();
    }

    @Test
    @DisplayName("IfDefenderIsEX — no matchea con un Pokémon normal")
    void ifDefenderIsEX_doesNotMatchRegularPokemon() {
        DamageCondition condition = new IfDefenderIsEX();

        assertThat(condition.matches(contextWithDefenderType(CardType.POKEMON_BASICO))).isFalse();
    }

    // --- IfDefenderHasType ------------------------------------------------

    @Test
    @DisplayName("IfDefenderHasType — matchea cuando el tipo del defensor coincide")
    void ifDefenderHasType_matchesOnSameType() {
        DamageCondition condition = new IfDefenderHasType(ElementType.GRASS);
        AttackContext ctx = AttackContext.builder()
                .defender(CardInPlay.builder()
                        .card(Card.builder().elementType(ElementType.GRASS).build())
                        .build())
                .build();

        assertThat(condition.matches(ctx)).isTrue();
        assertThat(condition.unitsIn(ctx)).isEqualTo(1);
    }

    @Test
    @DisplayName("IfDefenderHasType — no matchea con otro tipo")
    void ifDefenderHasType_doesNotMatchOtherType() {
        DamageCondition condition = new IfDefenderHasType(ElementType.GRASS);
        AttackContext ctx = AttackContext.builder()
                .defender(CardInPlay.builder()
                        .card(Card.builder().elementType(ElementType.WATER).build())
                        .build())
                .build();

        assertThat(condition.matches(ctx)).isFalse();
    }

    // --- IfBenchHas -------------------------------------------------------

    @Test
    @DisplayName("IfBenchHas — matchea si el Pokémon nombrado está en la banca propia")
    void ifBenchHas_matchesWhenNamedPokemonBenched() {
        DamageCondition condition = new IfBenchHas("Lunatone");
        AttackContext ctx = AttackContext.builder()
                .attackerBench(List.of(benchedNamed("Solrock"), benchedNamed("Lunatone")))
                .build();

        assertThat(condition.matches(ctx)).isTrue();
        assertThat(condition.unitsIn(ctx)).isEqualTo(1);
    }

    @Test
    @DisplayName("IfBenchHas — no matchea si el Pokémon no está en la banca")
    void ifBenchHas_doesNotMatchWhenAbsent() {
        DamageCondition condition = new IfBenchHas("Lunatone");
        AttackContext ctx = AttackContext.builder()
                .attackerBench(List.of(benchedNamed("Solrock")))
                .build();

        assertThat(condition.matches(ctx)).isFalse();
    }

    @Test
    @DisplayName("IfBenchHas — nombre en blanco es inválido")
    void ifBenchHas_rejectsBlankName() {
        assertThatThrownBy(() -> new IfBenchHas(" "))
                .isInstanceOf(IllegalArgumentException.class);
    }

    // --- helpers ----------------------------------------------------------

    private static AttackContext contextWithDefenderType(CardType type) {
        return AttackContext.builder()
                .defender(CardInPlay.builder().card(Card.builder().type(type).build()).build())
                .build();
    }

    private static CardInPlay benchedNamed(String name) {
        return CardInPlay.builder().card(Card.builder().name(name).build()).build();
    }

    private static AttackContext contextWithDefenderConditions(StatusCondition... conditions) {
        CardInPlay defender = CardInPlay.builder()
                .conditions(new ArrayList<>(List.of(conditions)))
                .build();
        return AttackContext.builder().defender(defender).build();
    }

    private static CardInPlay pokemonWithEnergies(ElementType... types) {
        List<Card> energies = new ArrayList<>();
        for (ElementType type : types) {
            energies.add(Card.builder().elementType(type).build());
        }
        return CardInPlay.builder().attachedEnergies(energies).build();
    }

    private static PlayerState playerWithPrizes(int count) {
        List<Card> prizes = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            prizes.add(Card.builder().build());
        }
        return PlayerState.builder().prizeCards(prizes).build();
    }
}
