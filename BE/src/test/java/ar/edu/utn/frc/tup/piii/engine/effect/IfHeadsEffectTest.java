package ar.edu.utn.frc.tup.piii.engine.effect;

import static org.assertj.core.api.Assertions.assertThat;

import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.effect.ability.passive.PassiveAbilityRegistry;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.status.StatusCondition;
import ar.edu.utn.frc.tup.piii.engine.status.DefaultStatusEffectManager;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class IfHeadsEffectTest {

    private static final PassiveAbilityRegistry NO_PASSIVES = new PassiveAbilityRegistry(Map.of());

    @Test
    @DisplayName("Cara: delega el efecto interno")
    void heads_runsInnerEffect() {
        CardInPlay defender = CardInPlay.builder().build();
        AttackEffectStrategy decorated = new IfHeadsEffect(
                () -> true,
                new ApplyConditionEffect(statusEffects(), Target.DEFENDER, StatusCondition.PARALIZADO, NO_PASSIVES));

        decorated.applyPostDamage(context(defender));

        assertThat(defender.getConditions()).containsExactly(StatusCondition.PARALIZADO);
    }

    @Test
    @DisplayName("Cruz: el efecto interno no corre")
    void tails_skipsInnerEffect() {
        CardInPlay defender = CardInPlay.builder().build();
        AttackEffectStrategy decorated = new IfHeadsEffect(
                () -> false,
                new ApplyConditionEffect(statusEffects(), Target.DEFENDER, StatusCondition.PARALIZADO, NO_PASSIVES));

        decorated.applyPostDamage(context(defender));

        assertThat(defender.getConditions()).isEmpty();
    }

    @Test
    @DisplayName("Cara dispara los tres hooks del inner")
    void heads_runsAllHooks() {
        java.util.List<String> calls = new java.util.ArrayList<>();
        AttackEffectStrategy decorated = new IfHeadsEffect(() -> true, recordingInner(calls));

        AttackContext ctx = context(CardInPlay.builder().build());
        decorated.applySelections(ctx);
        decorated.applyCancelModifiers(ctx);
        decorated.applyPostDamage(ctx);

        assertThat(calls).containsExactly("selections", "cancel", "post");
    }

    @Test
    @DisplayName("Cruz omite los tres hooks del inner")
    void tails_skipsAllHooks() {
        java.util.List<String> calls = new java.util.ArrayList<>();
        AttackEffectStrategy decorated = new IfHeadsEffect(() -> false, recordingInner(calls));

        AttackContext ctx = context(CardInPlay.builder().build());
        decorated.applySelections(ctx);
        decorated.applyCancelModifiers(ctx);
        decorated.applyPostDamage(ctx);

        assertThat(calls).isEmpty();
    }

    private static AttackEffectStrategy recordingInner(java.util.List<String> calls) {
        return new AttackEffectStrategy() {
            @Override public void applySelections(AttackContext ctx)      { calls.add("selections"); }
            @Override public void applyCancelModifiers(AttackContext ctx) { calls.add("cancel"); }
            @Override public void applyPostDamage(AttackContext ctx)      { calls.add("post"); }
        };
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
