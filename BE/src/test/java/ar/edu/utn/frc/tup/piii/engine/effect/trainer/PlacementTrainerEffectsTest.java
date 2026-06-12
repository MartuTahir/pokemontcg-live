package ar.edu.utn.frc.tup.piii.engine.effect.trainer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

import ar.edu.utn.frc.tup.piii.engine.effect.EffectContext;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Placement Trainer effects (Tool and Stadium) carry no immediate state change:
 * the executor handles their placement and other engine components read the
 * ongoing effect. The contract worth pinning is their registry key ({@code cardId})
 * and that {@code apply} is a safe no-op — a typo in {@code cardId} would register
 * the card under the wrong key and surface as an unknown-card error at runtime.
 */
class PlacementTrainerEffectsTest {

    @Test
    @DisplayName("xy1-121 — Muscle Band declara su id y su apply es no-op")
    void muscleBand_keyAndNoOp() {
        MuscleBandEffect effect = new MuscleBandEffect();

        assertThat(effect.cardId()).isEqualTo("xy1-121");
        assertThatCode(() -> effect.apply(new GameState(), EffectContext.none())).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("xy1-117 — Fairy Garden declara su id y su apply es no-op")
    void fairyGarden_keyAndNoOp() {
        FairyGardenEffect effect = new FairyGardenEffect();

        assertThat(effect.cardId()).isEqualTo("xy1-117");
        assertThatCode(() -> effect.apply(new GameState(), EffectContext.none())).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("xy1-119 — Hard Charm declara su id y su apply es no-op")
    void hardCharm_keyAndNoOp() {
        HardCharmEffect effect = new HardCharmEffect();

        assertThat(effect.cardId()).isEqualTo("xy1-119");
        assertThatCode(() -> effect.apply(new GameState(), EffectContext.none())).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("xy1-126 — Shadow Circle declara su id y su apply es no-op")
    void shadowCircle_keyAndNoOp() {
        ShadowCircleEffect effect = new ShadowCircleEffect();

        assertThat(effect.cardId()).isEqualTo("xy1-126");
        assertThatCode(() -> effect.apply(new GameState(), EffectContext.none())).doesNotThrowAnyException();
    }
}
