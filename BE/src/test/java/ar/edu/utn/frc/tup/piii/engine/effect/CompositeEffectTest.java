package ar.edu.utn.frc.tup.piii.engine.effect;

import static org.assertj.core.api.Assertions.assertThat;

import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.effect.ability.passive.PassiveAbilityRegistry;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.status.StatusCondition;
import ar.edu.utn.frc.tup.piii.engine.status.DefaultStatusEffectManager;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CompositeEffectTest {

    private static final PassiveAbilityRegistry NO_PASSIVES = new PassiveAbilityRegistry(Map.of());

    @Test
    @DisplayName("applyPostDamage delega en los hijos en orden de declaracion")
    void postDamage_delegatesToChildrenInOrder() {
        CardInPlay defender = CardInPlay.builder().build();
        DefaultStatusEffectManager mgr = new DefaultStatusEffectManager(() -> true);

        AttackEffectStrategy composite = new CompositeEffect(List.of(
                new ApplyConditionEffect(mgr, Target.DEFENDER, StatusCondition.PARALIZADO, NO_PASSIVES),
                new ApplyConditionEffect(mgr, Target.DEFENDER, StatusCondition.ENVENENADO, NO_PASSIVES)));

        composite.applyPostDamage(context(defender));

        assertThat(defender.getConditions())
                .containsExactly(StatusCondition.PARALIZADO, StatusCondition.ENVENENADO);
    }

    @Test
    @DisplayName("applySelections y applyCancelModifiers tambien delegan en los hijos")
    void allHooks_delegateToChildren() {
        List<String> calls = new ArrayList<>();
        AttackEffectStrategy child = recordingChild(calls);
        AttackEffectStrategy composite = new CompositeEffect(List.of(child, child));

        AttackContext ctx = context(CardInPlay.builder().build());
        composite.applySelections(ctx);
        composite.applyCancelModifiers(ctx);
        composite.applyPostDamage(ctx);

        assertThat(calls).containsExactly(
                "selections", "selections",
                "cancel", "cancel",
                "post", "post");
    }

    @Test
    @DisplayName("Un composite vacio es un no-op seguro en los tres hooks")
    void emptyComposite_isSafeNoOp() {
        CardInPlay defender = CardInPlay.builder().build();
        AttackEffectStrategy composite = new CompositeEffect(List.of());
        AttackContext ctx = context(defender);

        composite.applySelections(ctx);
        composite.applyCancelModifiers(ctx);
        composite.applyPostDamage(ctx);

        assertThat(defender.getConditions()).isEmpty();
    }

    private static AttackEffectStrategy recordingChild(List<String> calls) {
        return new AttackEffectStrategy() {
            @Override public void applySelections(AttackContext ctx)      { calls.add("selections"); }
            @Override public void applyCancelModifiers(AttackContext ctx) { calls.add("cancel"); }
            @Override public void applyPostDamage(AttackContext ctx)      { calls.add("post"); }
        };
    }

    private static AttackContext context(CardInPlay defender) {
        return AttackContext.builder()
                .attacker(CardInPlay.builder().build())
                .defender(defender)
                .build();
    }
}
