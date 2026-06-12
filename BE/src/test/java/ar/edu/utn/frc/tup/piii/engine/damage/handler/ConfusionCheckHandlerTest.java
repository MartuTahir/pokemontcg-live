package ar.edu.utn.frc.tup.piii.engine.damage.handler;

import static org.assertj.core.api.Assertions.assertThat;

import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.status.StatusCondition;
import ar.edu.utn.frc.tup.piii.engine.status.CoinFlipper;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * RF-01c step 2. Confusion-on-attack: tails aborts the chain and puts 30 HP
 * of self-damage on the attacker (3 damage counters, RF-01e); heads is a
 * pass-through; a non-confused attacker never flips.
 */
class ConfusionCheckHandlerTest {

    @Test
    @DisplayName("Atacante no CONFUNDIDO → no flippea, no aborta, no auto-daño")
    void notConfused_skipsFlipAndDoesNothing() {
        ScriptedFlipper flipper = new ScriptedFlipper();
        AttackContext ctx = contextWithConditions();

        new ConfusionCheckHandler(flipper).handle(ctx);

        assertThat(ctx.isAborted()).isFalse();
        assertThat(ctx.getAdditionalAttackerDamage()).isZero();
        assertThat(flipper.calls).isZero();
    }

    @Test
    @DisplayName("CONFUNDIDO + cara → continúa la cadena, no auto-daño")
    void confusedHeads_continuesChain() {
        ScriptedFlipper flipper = new ScriptedFlipper(true);
        AttackContext ctx = contextWithConditions(StatusCondition.CONFUNDIDO);

        new ConfusionCheckHandler(flipper).handle(ctx);

        assertThat(ctx.isAborted()).isFalse();
        assertThat(ctx.getAdditionalAttackerDamage()).isZero();
        assertThat(flipper.calls).isEqualTo(1);
    }

    @Test
    @DisplayName("CONFUNDIDO + cruz → aborta y atacante recibe 30 HP de auto-daño")
    void confusedTails_abortsAndSelfDamages() {
        ScriptedFlipper flipper = new ScriptedFlipper(false);
        AttackContext ctx = contextWithConditions(StatusCondition.CONFUNDIDO);

        new ConfusionCheckHandler(flipper).handle(ctx);

        assertThat(ctx.isAborted()).isTrue();
        assertThat(ctx.getAdditionalAttackerDamage()).isEqualTo(30);
    }

    @Test
    @DisplayName("CONFUNDIDO coexiste con QUEMADO/ENVENENADO — el flip solo mira la confusión")
    void confusedAlongsideIndependentConditions_stillFlipsForConfusion() {
        ScriptedFlipper flipper = new ScriptedFlipper(false);
        AttackContext ctx = contextWithConditions(
                StatusCondition.CONFUNDIDO, StatusCondition.QUEMADO, StatusCondition.ENVENENADO);

        new ConfusionCheckHandler(flipper).handle(ctx);

        assertThat(ctx.isAborted()).isTrue();
        assertThat(ctx.getAdditionalAttackerDamage()).isEqualTo(30);
    }

    // --- helpers ------------------------------------------------------------

    private static AttackContext contextWithConditions(StatusCondition... conditions) {
        List<StatusCondition> list = new ArrayList<>(List.of(conditions));
        CardInPlay attacker = CardInPlay.builder().conditions(list).build();
        return AttackContext.builder().attacker(attacker).build();
    }

    /** Replays a fixed heads/tails sequence; counts how many times it was asked. */
    private static final class ScriptedFlipper implements CoinFlipper {
        private final boolean[] script;
        private int calls;

        private ScriptedFlipper(boolean... script) {
            this.script = script;
        }

        @Override
        public boolean flip() {
            return script[calls++];
        }
    }
}
