package ar.edu.utn.frc.tup.piii.engine.effect;

import static org.assertj.core.api.Assertions.assertThat;

import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.status.StatusCondition;
import ar.edu.utn.frc.tup.piii.engine.status.DefaultStatusEffectManager;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ConditionAttackEffectsTest {

    @Test
    @DisplayName("CoinFlipConditionEffect aplica la condiciÃ³n al defensor solo con cara")
    void coinFlipConditionEffect_appliesOnlyOnHeads() {
        CardInPlay defender = CardInPlay.builder().build();
        AttackContext ctx = context(defender);

        new CoinFlipConditionEffect(statusEffects(), () -> true, StatusCondition.PARALIZADO)
                .applyPostDamage(ctx);

        assertThat(defender.getConditions()).containsExactly(StatusCondition.PARALIZADO);

        CardInPlay tailsDefender = CardInPlay.builder().build();
        new CoinFlipConditionEffect(statusEffects(), () -> false, StatusCondition.PARALIZADO)
                .applyPostDamage(context(tailsDefender));

        assertThat(tailsDefender.getConditions()).isEmpty();
    }

    @Test
    @DisplayName("DualCoinFlipConditionEffect aplica una condiciÃ³n para cara y otra para cruz")
    void dualCoinFlipConditionEffect_usesHeadsOrTailsCondition() {
        CardInPlay headsDefender = CardInPlay.builder().build();
        new DualCoinFlipConditionEffect(
                statusEffects(), () -> true, StatusCondition.DORMIDO, StatusCondition.CONFUNDIDO)
                .applyPostDamage(context(headsDefender));

        assertThat(headsDefender.getConditions()).containsExactly(StatusCondition.DORMIDO);

        CardInPlay tailsDefender = CardInPlay.builder().build();
        new DualCoinFlipConditionEffect(
                statusEffects(), () -> false, StatusCondition.DORMIDO, StatusCondition.CONFUNDIDO)
                .applyPostDamage(context(tailsDefender));

        assertThat(tailsDefender.getConditions()).containsExactly(StatusCondition.CONFUNDIDO);
    }

    @Test
    @DisplayName("InflictMultipleConditionsEffect aplica condiciones compatibles en orden")
    void inflictMultipleConditionsEffect_appliesAllCompatibleConditions() {
        CardInPlay defender = CardInPlay.builder().build();

        new InflictMultipleConditionsEffect(statusEffects(), List.of(
                StatusCondition.PARALIZADO,
                StatusCondition.ENVENENADO))
                .applyPostDamage(context(defender));

        assertThat(defender.getConditions())
                .containsExactly(StatusCondition.PARALIZADO, StatusCondition.ENVENENADO);
    }

    @Test
    @DisplayName("InflictSelfConditionEffect aplica la condiciÃ³n al atacante")
    void inflictSelfConditionEffect_targetsAttacker() {
        CardInPlay attacker = CardInPlay.builder().build();
        CardInPlay defender = CardInPlay.builder().build();
        AttackContext ctx = AttackContext.builder().attacker(attacker).defender(defender).build();

        new InflictSelfConditionEffect(statusEffects(), StatusCondition.DORMIDO)
                .applyPostDamage(ctx);

        assertThat(attacker.getConditions()).containsExactly(StatusCondition.DORMIDO);
        assertThat(defender.getConditions()).isEmpty();
    }

    @Test
    @DisplayName("InflictBothActiveConditionEffect aplica la condiciÃ³n a ambos activos")
    void inflictBothActiveConditionEffect_targetsBothActives() {
        CardInPlay attacker = CardInPlay.builder().build();
        CardInPlay defender = CardInPlay.builder().build();
        AttackContext ctx = AttackContext.builder().attacker(attacker).defender(defender).build();

        new InflictBothActiveConditionEffect(statusEffects(), StatusCondition.CONFUNDIDO)
                .applyPostDamage(ctx);

        assertThat(attacker.getConditions()).containsExactly(StatusCondition.CONFUNDIDO);
        assertThat(defender.getConditions()).containsExactly(StatusCondition.CONFUNDIDO);
    }

    private static DefaultStatusEffectManager statusEffects() {
        return new DefaultStatusEffectManager(() -> true);
    }

    private static AttackContext context(CardInPlay defender) {
        return AttackContext.builder()
                .attacker(CardInPlay.builder().build())
                .defender(defender)
                .build();
    }
}
