package ar.edu.utn.frc.tup.piii.engine.status;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Iterator;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * The {@code flipN(int)} default method aggregates {@code times} calls to
 * {@link CoinFlipper#flip()} into a {@link FlipNResult} (#468). The test uses a
 * scripted coin so the sequence is deterministic.
 */
class CoinFlipperFlipNTest {

    @Test
    @DisplayName("flipN(0) → 0 flips, 0 heads, 0 tails")
    void flipN_zero_returnsEmptyResult() {
        FlipNResult result = scripted(List.of()).flipN(0);

        assertThat(result.heads()).isZero();
        assertThat(result.tails()).isZero();
        assertThat(result.total()).isZero();
    }

    @Test
    @DisplayName("flipN(N) cuenta heads y tails de la secuencia scripteada")
    void flipN_aggregatesScriptedSequence() {
        FlipNResult result = scripted(List.of(true, false, true, true, false)).flipN(5);

        assertThat(result.heads()).isEqualTo(3);
        assertThat(result.tails()).isEqualTo(2);
        assertThat(result.total()).isEqualTo(5);
    }

    @Test
    @DisplayName("flipN con todas heads → tails = 0")
    void flipN_allHeads() {
        FlipNResult result = scripted(List.of(true, true, true)).flipN(3);

        assertThat(result.heads()).isEqualTo(3);
        assertThat(result.tails()).isZero();
    }

    @Test
    @DisplayName("flipN con N negativo lanza IllegalArgumentException")
    void flipN_negative_throws() {
        CoinFlipper coin = scripted(List.of());

        assertThatThrownBy(() -> coin.flipN(-1))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("non-negative");
    }

    @Test
    @DisplayName("FlipNResult rechaza heads/tails negativos")
    void flipNResult_negativeFields_throw() {
        assertThatThrownBy(() -> new FlipNResult(-1, 0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new FlipNResult(0, -1))
                .isInstanceOf(IllegalArgumentException.class);
    }

    private static CoinFlipper scripted(List<Boolean> sequence) {
        Iterator<Boolean> it = sequence.iterator();
        return () -> {
            if (!it.hasNext()) {
                throw new IllegalStateException("scripted coin exhausted");
            }
            return it.next();
        };
    }
}
