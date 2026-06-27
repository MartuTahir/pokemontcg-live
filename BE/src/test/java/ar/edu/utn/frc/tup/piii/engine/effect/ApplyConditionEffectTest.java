package ar.edu.utn.frc.tup.piii.engine.effect;

import static org.assertj.core.api.Assertions.assertThat;

import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.status.StatusCondition;
import ar.edu.utn.frc.tup.piii.engine.status.DefaultStatusEffectManager;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ApplyConditionEffectTest {

    @Test
    @DisplayName("Target.DEFENDER aplica la condicion solo al defensor")
    void defenderTarget_appliesOnlyToDefender() {
        CardInPlay attacker = CardInPlay.builder().build();
        CardInPlay defender = CardInPlay.builder().build();

        new ApplyConditionEffect(statusEffects(), Target.DEFENDER, StatusCondition.ENVENENADO)
                .applyPostDamage(context(attacker, defender));

        assertThat(defender.getConditions()).containsExactly(StatusCondition.ENVENENADO);
        assertThat(attacker.getConditions()).isEmpty();
    }

    @Test
    @DisplayName("Target.ATTACKER aplica la condicion solo al atacante")
    void attackerTarget_appliesOnlyToAttacker() {
        CardInPlay attacker = CardInPlay.builder().build();
        CardInPlay defender = CardInPlay.builder().build();

        new ApplyConditionEffect(statusEffects(), Target.ATTACKER, StatusCondition.DORMIDO)
                .applyPostDamage(context(attacker, defender));

        assertThat(attacker.getConditions()).containsExactly(StatusCondition.DORMIDO);
        assertThat(defender.getConditions()).isEmpty();
    }

    @Test
    @DisplayName("Target.BOTH_ACTIVE aplica la condicion a ambos activos")
    void bothActiveTarget_appliesToBoth() {
        CardInPlay attacker = CardInPlay.builder().build();
        CardInPlay defender = CardInPlay.builder().build();

        new ApplyConditionEffect(statusEffects(), Target.BOTH_ACTIVE, StatusCondition.CONFUNDIDO)
                .applyPostDamage(context(attacker, defender));

        assertThat(attacker.getConditions()).containsExactly(StatusCondition.CONFUNDIDO);
        assertThat(defender.getConditions()).containsExactly(StatusCondition.CONFUNDIDO);
    }

    @Test
    @DisplayName("Targets ajenos al dominio de status conditions explotan")
    void rejectsNonStatusTarget() {
        AttackContext ctx = context(
                CardInPlay.builder().build(), CardInPlay.builder().build());
        ApplyConditionEffect effect = new ApplyConditionEffect(
                statusEffects(), Target.OWN_ACTIVE, StatusCondition.ENVENENADO);

        org.assertj.core.api.Assertions.assertThatThrownBy(() -> effect.applyPostDamage(ctx))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("OWN_ACTIVE");
    }

    @Test
    @DisplayName("applySelections y applyCancelModifiers son no-op para esta leaf")
    void otherHooks_areNoOp() {
        CardInPlay attacker = CardInPlay.builder().build();
        CardInPlay defender = CardInPlay.builder().build();
        AttackContext ctx = context(attacker, defender);

        ApplyConditionEffect effect = new ApplyConditionEffect(
                statusEffects(), Target.DEFENDER, StatusCondition.PARALIZADO);

        effect.applySelections(ctx);
        effect.applyCancelModifiers(ctx);

        assertThat(attacker.getConditions()).isEmpty();
        assertThat(defender.getConditions()).isEmpty();
    }

    private static DefaultStatusEffectManager statusEffects() {
        return new DefaultStatusEffectManager(() -> true);
    }

    private static AttackContext context(CardInPlay attacker, CardInPlay defender) {
        return AttackContext.builder()
                .attacker(attacker)
                .defender(defender)
                .selectedTargets(List.of())
                .build();
    }
}
