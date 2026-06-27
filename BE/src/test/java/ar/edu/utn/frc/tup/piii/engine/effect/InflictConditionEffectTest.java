package ar.edu.utn.frc.tup.piii.engine.effect;

import static org.assertj.core.api.Assertions.assertThat;

import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.status.StatusCondition;
import ar.edu.utn.frc.tup.piii.engine.status.StatusEffectManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * RF-01c step 7 via Strategy: an attack whose effect text inflicts a special
 * condition delegates to the {@link StatusEffectManager} (single source of the
 * RF-01e compatibility rules) and never touches the computed damage — the
 * damage math belongs to step 6 exclusively.
 */
class InflictConditionEffectTest {

    @Test
    @DisplayName("Post-daño → aplica la condición al defensor vía StatusEffectManager")
    void postDamage_appliesConditionToDefenderThroughTheManager() {
        RecordingStatusEffects statusEffects = new RecordingStatusEffects();
        CardInPlay defender = CardInPlay.builder().build();
        AttackContext ctx = AttackContext.builder().defender(defender).damage(30).build();

        new InflictConditionEffect(statusEffects, StatusCondition.ENVENENADO)
                .applyPostDamage(ctx);

        assertThat(statusEffects.target).isSameAs(defender);
        assertThat(statusEffects.condition).isEqualTo(StatusCondition.ENVENENADO);
        assertThat(ctx.getDamage())
                .as("el paso 7 no recalcula el daño (RF-01c)")
                .isEqualTo(30);
        assertThat(ctx.isAborted()).isFalse();
    }

    @Test
    @DisplayName("Los hooks de selección y anulación quedan en no-op")
    void selectionAndCancellationHooks_remainNoOp() {
        RecordingStatusEffects statusEffects = new RecordingStatusEffects();
        AttackContext ctx = AttackContext.builder().build();
        InflictConditionEffect effect =
                new InflictConditionEffect(statusEffects, StatusCondition.DORMIDO);

        effect.applySelections(ctx);
        effect.applyCancelModifiers(ctx);

        assertThat(statusEffects.target)
                .as("solo applyPostDamage debe llegar al StatusEffectManager")
                .isNull();
    }

    @Test
    @DisplayName("Strategy real + StatusEffectManager real â†’ deja la condiciÃ³n en el defensor")
    void postDamage_withRealStatusManager_mutatesDefenderConditions() {
        ar.edu.utn.frc.tup.piii.engine.status.DefaultStatusEffectManager statusEffects =
                new ar.edu.utn.frc.tup.piii.engine.status.DefaultStatusEffectManager(() -> true);
        CardInPlay defender = CardInPlay.builder().build();
        AttackContext ctx = AttackContext.builder().defender(defender).build();

        new InflictConditionEffect(statusEffects, StatusCondition.DORMIDO)
                .applyPostDamage(ctx);

        assertThat(defender.getConditions()).containsExactly(StatusCondition.DORMIDO);
    }

    /** Records the single apply() call the strategy is expected to make. */
    private static final class RecordingStatusEffects implements StatusEffectManager {
        private CardInPlay target;
        private StatusCondition condition;

        @Override
        public void apply(CardInPlay target, StatusCondition condition) {
            this.target = target;
            this.condition = condition;
        }

        @Override
        public void processBetweenTurns(GameState state) {
            // not exercised by this strategy
        }

        @Override
        public void clear(CardInPlay target) {
            // not exercised by this strategy
        }
    }
}
