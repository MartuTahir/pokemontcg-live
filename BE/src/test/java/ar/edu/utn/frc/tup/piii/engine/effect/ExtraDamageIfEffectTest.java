package ar.edu.utn.frc.tup.piii.engine.effect;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.effect.DamageCondition.IfDefenderHasStatus;
import ar.edu.utn.frc.tup.piii.engine.effect.DamageCondition.PerEnergyAttached;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.ElementType;
import ar.edu.utn.frc.tup.piii.engine.model.status.StatusCondition;
import ar.edu.utn.frc.tup.piii.engine.status.CoinFlipper;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * The leaf accumulates {@code extraPerUnit * units} into {@code extraBaseDamage}
 * when its {@link DamageCondition} matches, and leaves the context untouched
 * otherwise (#466). The coin-flip variant is exercised through {@link IfHeadsEffect}.
 */
class ExtraDamageIfEffectTest {

    @Test
    @DisplayName("Condición fija que matchea → suma extraPerUnit (units = 1)")
    void fixedCondition_matches_addsFlatBonus() {
        ExtraDamageIfEffect effect =
                new ExtraDamageIfEffect(new IfDefenderHasStatus(StatusCondition.DORMIDO), 30);
        AttackContext ctx = contextWithDefenderConditions(StatusCondition.DORMIDO);

        effect.applyDamageModifier(ctx);

        assertThat(ctx.getExtraBaseDamage()).isEqualTo(30);
    }

    @Test
    @DisplayName("Condición que no matchea → extraBaseDamage queda en 0")
    void condition_doesNotMatch_leavesContextUntouched() {
        ExtraDamageIfEffect effect =
                new ExtraDamageIfEffect(new IfDefenderHasStatus(StatusCondition.DORMIDO), 30);
        AttackContext ctx = contextWithDefenderConditions(StatusCondition.ENVENENADO);

        effect.applyDamageModifier(ctx);

        assertThat(ctx.getExtraBaseDamage()).isZero();
    }

    @Test
    @DisplayName("Condición per-unit → suma extraPerUnit por cada unidad contada")
    void perUnitCondition_addsBonusPerUnit() {
        ExtraDamageIfEffect effect =
                new ExtraDamageIfEffect(new PerEnergyAttached(Target.ATTACKER, ElementType.FIRE), 20);
        AttackContext ctx = AttackContext.builder()
                .attacker(pokemonWithEnergies(ElementType.FIRE, ElementType.FIRE, ElementType.FIRE))
                .build();

        effect.applyDamageModifier(ctx);

        // 20 * 3 Fire Energies = 60
        assertThat(ctx.getExtraBaseDamage()).isEqualTo(60);
    }

    @Test
    @DisplayName("Acumula sobre un extraBaseDamage previo en vez de pisarlo")
    void accumulatesOverExistingExtraBaseDamage() {
        ExtraDamageIfEffect effect =
                new ExtraDamageIfEffect(new IfDefenderHasStatus(StatusCondition.DORMIDO), 30);
        AttackContext ctx = contextWithDefenderConditions(StatusCondition.DORMIDO);
        ctx.setExtraBaseDamage(10);

        effect.applyDamageModifier(ctx);

        assertThat(ctx.getExtraBaseDamage()).isEqualTo(40);
    }

    @Test
    @DisplayName("Variante coin-flip — cara: el bono se aplica a través de IfHeadsEffect")
    void wrappedInIfHeads_appliesOnHeads() {
        AttackEffectStrategy effect = new IfHeadsEffect(
                always(true),
                new ExtraDamageIfEffect(new IfDefenderHasStatus(StatusCondition.DORMIDO), 30));
        AttackContext ctx = contextWithDefenderConditions(StatusCondition.DORMIDO);

        effect.applyDamageModifier(ctx);

        assertThat(ctx.getExtraBaseDamage()).isEqualTo(30);
    }

    @Test
    @DisplayName("Variante coin-flip — cruz: IfHeadsEffect no aplica el bono")
    void wrappedInIfHeads_noBonusOnTails() {
        AttackEffectStrategy effect = new IfHeadsEffect(
                always(false),
                new ExtraDamageIfEffect(new IfDefenderHasStatus(StatusCondition.DORMIDO), 30));
        AttackContext ctx = contextWithDefenderConditions(StatusCondition.DORMIDO);

        effect.applyDamageModifier(ctx);

        assertThat(ctx.getExtraBaseDamage()).isZero();
    }

    @Test
    @DisplayName("extraPerUnit no múltiplo de 10 es inválido")
    void rejectsNonMultipleOfTen() {
        assertThatThrownBy(() ->
                new ExtraDamageIfEffect(new IfDefenderHasStatus(StatusCondition.DORMIDO), 25))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("condition null es inválido")
    void rejectsNullCondition() {
        assertThatThrownBy(() -> new ExtraDamageIfEffect(null, 30))
                .isInstanceOf(IllegalArgumentException.class);
    }

    // --- helpers ----------------------------------------------------------

    private static CoinFlipper always(boolean heads) {
        return () -> heads;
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
}
