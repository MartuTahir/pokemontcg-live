package ar.edu.utn.frc.tup.piii.engine.effect;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Resolution of {@link DefaultTrainerEffectRegistry} (RF-02): a hit returns the
 * strategy keyed by card id, a miss returns empty (no exception, the engine is
 * never broken), and colliding ids fail fast at construction.
 */
class DefaultTrainerEffectRegistryTest {

    @Test
    @DisplayName("RF-02 — find devuelve la estrategia registrada para ese id (hit)")
    void find_returnsStrategy_onHit() {
        TrainerEffectStrategy potion = strategy("xy1-128");
        TrainerEffectRegistry registry =
                new DefaultTrainerEffectRegistry(List.of(strategy("xy1-122"), potion));

        assertThat(registry.find("xy1-128")).containsSame(potion);
    }

    @Test
    @DisplayName("RF-02 — find devuelve vacío para un id desconocido (miss), no lanza")
    void find_returnsEmpty_onMiss() {
        TrainerEffectRegistry registry =
                new DefaultTrainerEffectRegistry(List.of(strategy("xy1-122")));

        assertThat(registry.find("xy1-999")).isEmpty();
    }

    @Test
    @DisplayName("RF-02 — dos estrategias con el mismo id fallan al construir el registry")
    void construction_failsFast_onDuplicateId() {
        List<TrainerEffectStrategy> colliding = List.of(strategy("xy1-122"), strategy("xy1-122"));

        assertThatThrownBy(() -> new DefaultTrainerEffectRegistry(colliding))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("xy1-122");
    }

    /** Minimal stand-in strategy so registry behaviour is tested in isolation. */
    private TrainerEffectStrategy strategy(String id) {
        return new TrainerEffectStrategy() {
            @Override
            public String cardId() {
                return id;
            }

            @Override
            public void apply(GameState state, EffectContext context) {
                // no-op: this test only exercises resolution
            }
        };
    }
}
