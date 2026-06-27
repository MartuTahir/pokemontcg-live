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

class IfHeadsElseTailsEffectTest {

    private static final PassiveAbilityRegistry NO_PASSIVES = new PassiveAbilityRegistry(Map.of());

    @Test
    @DisplayName("Cara: dispara onHeads, ignora onTails")
    void heads_runsOnHeadsBranch() {
        CardInPlay defender = CardInPlay.builder().build();
        DefaultStatusEffectManager mgr = new DefaultStatusEffectManager(() -> true);

        AttackEffectStrategy decorated = new IfHeadsElseTailsEffect(
                () -> true,
                new ApplyConditionEffect(mgr, Target.DEFENDER, StatusCondition.DORMIDO, NO_PASSIVES),
                new ApplyConditionEffect(mgr, Target.DEFENDER, StatusCondition.CONFUNDIDO, NO_PASSIVES));

        decorated.applyPostDamage(context(defender));

        assertThat(defender.getConditions()).containsExactly(StatusCondition.DORMIDO);
    }

    @Test
    @DisplayName("Cruz: dispara onTails, ignora onHeads")
    void tails_runsOnTailsBranch() {
        CardInPlay defender = CardInPlay.builder().build();
        DefaultStatusEffectManager mgr = new DefaultStatusEffectManager(() -> true);

        AttackEffectStrategy decorated = new IfHeadsElseTailsEffect(
                () -> false,
                new ApplyConditionEffect(mgr, Target.DEFENDER, StatusCondition.DORMIDO, NO_PASSIVES),
                new ApplyConditionEffect(mgr, Target.DEFENDER, StatusCondition.CONFUNDIDO, NO_PASSIVES));

        decorated.applyPostDamage(context(defender));

        assertThat(defender.getConditions()).containsExactly(StatusCondition.CONFUNDIDO);
    }

    @Test
    @DisplayName("La decision Cara/Cruz se aplica a los tres hooks")
    void allHooks_routedByCoin() {
        java.util.List<String> calls = new java.util.ArrayList<>();
        AttackEffectStrategy heads = new AttackEffectStrategy() {
            @Override public void applySelections(AttackContext ctx)      { calls.add("h-selections"); }
            @Override public void applyCancelModifiers(AttackContext ctx) { calls.add("h-cancel"); }
            @Override public void applyPostDamage(AttackContext ctx)      { calls.add("h-post"); }
        };
        AttackEffectStrategy tails = new AttackEffectStrategy() {
            @Override public void applySelections(AttackContext ctx)      { calls.add("t-selections"); }
            @Override public void applyCancelModifiers(AttackContext ctx) { calls.add("t-cancel"); }
            @Override public void applyPostDamage(AttackContext ctx)      { calls.add("t-post"); }
        };

        AttackEffectStrategy decorated = new IfHeadsElseTailsEffect(() -> true, heads, tails);
        AttackContext ctx = context(CardInPlay.builder().build());

        decorated.applySelections(ctx);
        decorated.applyCancelModifiers(ctx);
        decorated.applyPostDamage(ctx);

        assertThat(calls).containsExactly("h-selections", "h-cancel", "h-post");
    }

    private static AttackContext context(CardInPlay defender) {
        return AttackContext.builder()
                .attacker(CardInPlay.builder().build())
                .defender(defender)
                .build();
    }
}
