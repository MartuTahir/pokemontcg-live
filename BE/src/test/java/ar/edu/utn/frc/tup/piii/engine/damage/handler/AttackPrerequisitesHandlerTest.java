package ar.edu.utn.frc.tup.piii.engine.damage.handler;

import static org.assertj.core.api.Assertions.assertThat;

import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.status.StatusCondition;
import ar.edu.utn.frc.tup.piii.engine.status.StatusEffectManager;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * RF-01c step 4. Aborts when {@link StatusEffectManager#canAttack(CardInPlay)}
 * returns {@code false}. Covers each blocking condition explicitly, plus the
 * happy path and the boundary cases (an attacker that is hurt but not blocked
 * still attacks).
 */
class AttackPrerequisitesHandlerTest {

    /** Default real manager exposes the default {@code canAttack} predicate. */
    private final StatusEffectManager manager = new StatusEffectManager() {
        @Override
        public void apply(CardInPlay target, StatusCondition condition) {
            throw new UnsupportedOperationException("not used in this test");
        }

        @Override
        public void processBetweenTurns(GameState state) {
            throw new UnsupportedOperationException("not used in this test");
        }

        @Override
        public void clear(CardInPlay target) {
            throw new UnsupportedOperationException("not used in this test");
        }
    };

    @Test
    @DisplayName("Sin condiciones bloqueantes → no aborta")
    void noBlockingCondition_doesNotAbort() {
        AttackContext ctx = contextWithConditions();

        new AttackPrerequisitesHandler(manager).handle(ctx);

        assertThat(ctx.isAborted()).isFalse();
    }

    @Test
    @DisplayName("Atacante DORMIDO → aborta")
    void asleepAttacker_aborts() {
        AttackContext ctx = contextWithConditions(StatusCondition.DORMIDO);

        new AttackPrerequisitesHandler(manager).handle(ctx);

        assertThat(ctx.isAborted()).isTrue();
    }

    @Test
    @DisplayName("Atacante PARALIZADO → aborta")
    void paralyzedAttacker_aborts() {
        AttackContext ctx = contextWithConditions(StatusCondition.PARALIZADO);

        new AttackPrerequisitesHandler(manager).handle(ctx);

        assertThat(ctx.isAborted()).isTrue();
    }

    @Test
    @DisplayName("QUEMADO/ENVENENADO/CONFUNDIDO no bloquean el ataque por sí mismos")
    void nonBlockingConditions_doNotAbort() {
        AttackContext ctx = contextWithConditions(
                StatusCondition.QUEMADO, StatusCondition.ENVENENADO, StatusCondition.CONFUNDIDO);

        new AttackPrerequisitesHandler(manager).handle(ctx);

        assertThat(ctx.isAborted()).isFalse();
    }

    @Test
    @DisplayName("La decisión sale del StatusEffectManager — un manager stub que dice 'no' aborta igual")
    void delegatesVerdictToStatusEffectManager() {
        StatusEffectManager alwaysBlocks = new StatusEffectManager() {
            @Override
            public void apply(CardInPlay target, StatusCondition condition) {}

            @Override
            public void processBetweenTurns(GameState state) {}

            @Override
            public void clear(CardInPlay target) {}

            @Override
            public boolean canAttack(CardInPlay attacker) {
                return false;
            }
        };
        AttackContext ctx = contextWithConditions();

        new AttackPrerequisitesHandler(alwaysBlocks).handle(ctx);

        assertThat(ctx.isAborted()).isTrue();
    }

    // --- helpers ------------------------------------------------------------

    private static AttackContext contextWithConditions(StatusCondition... conditions) {
        List<StatusCondition> list = new ArrayList<>(List.of(conditions));
        CardInPlay attacker = CardInPlay.builder().conditions(list).build();
        return AttackContext.builder().attacker(attacker).build();
    }
}
