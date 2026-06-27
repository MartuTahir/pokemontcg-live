package ar.edu.utn.frc.tup.piii.engine.effect;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class DiscardAttachedToolEffectTest {

    private static final Card MUSCLE_BAND =
            Card.builder().id("xy1-121").name("Muscle Band").build();

    private static AttackContext contextWithBothSides(
            CardInPlay attacker, PlayerState attackerSide,
            CardInPlay defender, PlayerState defenderSide) {
        return AttackContext.builder()
                .attacker(attacker)
                .defender(defender)
                .attackerSide(attackerSide)
                .defenderSide(defenderSide)
                .selectedTargets(List.of())
                .build();
    }

    private static PlayerState emptyPlayerSide() {
        return PlayerState.builder()
                .discardPile(new ArrayList<>())
                .build();
    }

    @Test
    @DisplayName("DEFENDER: discards the tool from the defender, tool lands in defender's discard")
    void defender_discardsTool() {
        CardInPlay defender = CardInPlay.builder().attachedTool(MUSCLE_BAND).build();
        PlayerState defSide = emptyPlayerSide();
        AttackContext ctx = contextWithBothSides(
                CardInPlay.builder().build(), emptyPlayerSide(), defender, defSide);

        new DiscardAttachedToolEffect(Target.DEFENDER).applyCancelModifiers(ctx);

        assertThat(defender.getAttachedTool()).isNull();
        assertThat(defSide.getDiscardPile()).containsExactly(MUSCLE_BAND);
    }

    @Test
    @DisplayName("ATTACKER: discards the tool from the attacker, tool lands in attacker's discard")
    void attacker_discardsTool() {
        CardInPlay attacker = CardInPlay.builder().attachedTool(MUSCLE_BAND).build();
        PlayerState atkSide = emptyPlayerSide();
        AttackContext ctx = contextWithBothSides(
                attacker, atkSide, CardInPlay.builder().build(), emptyPlayerSide());

        new DiscardAttachedToolEffect(Target.ATTACKER).applyCancelModifiers(ctx);

        assertThat(attacker.getAttachedTool()).isNull();
        assertThat(atkSide.getDiscardPile()).containsExactly(MUSCLE_BAND);
    }

    @Test
    @DisplayName("No tool attached: no-op")
    void noTool_isNoOp() {
        CardInPlay defender = CardInPlay.builder().build(); // no tool
        PlayerState defSide = emptyPlayerSide();
        AttackContext ctx = contextWithBothSides(
                CardInPlay.builder().build(), emptyPlayerSide(), defender, defSide);

        new DiscardAttachedToolEffect(Target.DEFENDER).applyCancelModifiers(ctx);

        assertThat(defender.getAttachedTool()).isNull();
        assertThat(defSide.getDiscardPile()).isEmpty();
    }

    @Test
    @DisplayName("Null defender side: no-op, no NPE")
    void nullDefenderSide_isNoOp() {
        CardInPlay defender = CardInPlay.builder().attachedTool(MUSCLE_BAND).build();
        AttackContext ctx = contextWithBothSides(
                CardInPlay.builder().build(), emptyPlayerSide(), defender, null);

        new DiscardAttachedToolEffect(Target.DEFENDER).applyCancelModifiers(ctx);

        // tool must NOT be removed since we couldn't add it anywhere
        assertThat(defender.getAttachedTool()).isEqualTo(MUSCLE_BAND);
    }

    @Test
    @DisplayName("Null defender pokemon: no-op, no NPE")
    void nullDefenderPokemon_isNoOp() {
        AttackContext ctx = AttackContext.builder()
                .attacker(CardInPlay.builder().build())
                .defender(null)
                .defenderSide(emptyPlayerSide())
                .selectedTargets(List.of())
                .build();

        new DiscardAttachedToolEffect(Target.DEFENDER).applyCancelModifiers(ctx);
        // no exception expected
    }

    @Test
    @DisplayName("Unsupported target throws IllegalArgumentException")
    void rejectsUnsupportedTarget() {
        AttackContext ctx = contextWithBothSides(
                CardInPlay.builder().build(), emptyPlayerSide(),
                CardInPlay.builder().build(), emptyPlayerSide());

        assertThatThrownBy(() ->
                new DiscardAttachedToolEffect(Target.BOTH_ACTIVE).applyCancelModifiers(ctx))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("BOTH_ACTIVE");
    }

    @Test
    @DisplayName("Effect runs in applyCancelModifiers (step 5), not in applyPostDamage (step 7)")
    void hookIsApplyCancelModifiers() {
        CardInPlay defender = CardInPlay.builder().attachedTool(MUSCLE_BAND).build();
        PlayerState defSide = emptyPlayerSide();
        AttackContext ctx = contextWithBothSides(
                CardInPlay.builder().build(), emptyPlayerSide(), defender, defSide);

        DiscardAttachedToolEffect effect = new DiscardAttachedToolEffect(Target.DEFENDER);

        // applyPostDamage must NOT remove the tool
        effect.applyPostDamage(ctx);
        assertThat(defender.getAttachedTool()).isEqualTo(MUSCLE_BAND);

        // applyCancelModifiers MUST remove the tool
        effect.applyCancelModifiers(ctx);
        assertThat(defender.getAttachedTool()).isNull();
    }
}
