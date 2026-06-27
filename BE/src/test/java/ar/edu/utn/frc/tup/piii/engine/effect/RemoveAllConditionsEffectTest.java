package ar.edu.utn.frc.tup.piii.engine.effect;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.status.StatusCondition;
import ar.edu.utn.frc.tup.piii.engine.status.DefaultStatusEffectManager;
import ar.edu.utn.frc.tup.piii.engine.status.StatusEffectManager;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class RemoveAllConditionsEffectTest {

    private static StatusEffectManager statusEffects() {
        return new DefaultStatusEffectManager(() -> true);
    }

    private static CardInPlay conditioned(StatusCondition... conditions) {
        CardInPlay card = CardInPlay.builder().build();
        StatusEffectManager mgr = statusEffects();
        for (StatusCondition c : conditions) {
            mgr.apply(card, c);
        }
        return card;
    }

    private static AttackContext context(CardInPlay attacker, CardInPlay defender) {
        return AttackContext.builder()
                .attacker(attacker)
                .defender(defender)
                .selectedTargets(List.of())
                .build();
    }

    @Test
    @DisplayName("ATTACKER: removes all conditions from the attacker, defender untouched")
    void attacker_removesConditionsFromAttacker() {
        CardInPlay attacker = conditioned(StatusCondition.ENVENENADO);
        CardInPlay defender = conditioned(StatusCondition.DORMIDO);
        StatusEffectManager mgr = statusEffects();

        new RemoveAllConditionsEffect(mgr, Target.ATTACKER)
                .applyPostDamage(context(attacker, defender));

        assertThat(attacker.getConditions()).isEmpty();
        assertThat(defender.getConditions()).containsExactly(StatusCondition.DORMIDO);
    }

    @Test
    @DisplayName("DEFENDER: removes all conditions from the defender, attacker untouched")
    void defender_removesConditionsFromDefender() {
        CardInPlay attacker = conditioned(StatusCondition.PARALIZADO);
        CardInPlay defender = conditioned(StatusCondition.CONFUNDIDO);
        StatusEffectManager mgr = statusEffects();

        new RemoveAllConditionsEffect(mgr, Target.DEFENDER)
                .applyPostDamage(context(attacker, defender));

        assertThat(defender.getConditions()).isEmpty();
        assertThat(attacker.getConditions()).containsExactly(StatusCondition.PARALIZADO);
    }

    @Test
    @DisplayName("BOTH_ACTIVE: removes conditions from both active Pokemon")
    void bothActive_removesBoth() {
        CardInPlay attacker = conditioned(StatusCondition.ENVENENADO);
        CardInPlay defender = conditioned(StatusCondition.DORMIDO);
        StatusEffectManager mgr = statusEffects();

        new RemoveAllConditionsEffect(mgr, Target.BOTH_ACTIVE)
                .applyPostDamage(context(attacker, defender));

        assertThat(attacker.getConditions()).isEmpty();
        assertThat(defender.getConditions()).isEmpty();
    }

    @Test
    @DisplayName("No-op when the target has no conditions")
    void noConditions_isNoOp() {
        CardInPlay attacker = CardInPlay.builder().build();
        CardInPlay defender = CardInPlay.builder().build();
        StatusEffectManager mgr = statusEffects();

        new RemoveAllConditionsEffect(mgr, Target.ATTACKER)
                .applyPostDamage(context(attacker, defender));

        assertThat(attacker.getConditions()).isEmpty();
    }

    @Test
    @DisplayName("Unsupported target throws IllegalArgumentException")
    void rejectsUnsupportedTarget() {
        StatusEffectManager mgr = statusEffects();
        AttackContext ctx = context(CardInPlay.builder().build(), CardInPlay.builder().build());

        assertThatThrownBy(() ->
                new RemoveAllConditionsEffect(mgr, Target.OWN_ACTIVE).applyPostDamage(ctx))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("OWN_ACTIVE");
    }

    @Test
    @DisplayName("applySelections and applyCancelModifiers are no-ops")
    void otherHooks_areNoOp() {
        CardInPlay attacker = conditioned(StatusCondition.ENVENENADO);
        AttackContext ctx = context(attacker, CardInPlay.builder().build());
        StatusEffectManager mgr = statusEffects();

        RemoveAllConditionsEffect effect = new RemoveAllConditionsEffect(mgr, Target.ATTACKER);
        effect.applySelections(ctx);
        effect.applyCancelModifiers(ctx);

        assertThat(attacker.getConditions()).containsExactly(StatusCondition.ENVENENADO);
    }
}
