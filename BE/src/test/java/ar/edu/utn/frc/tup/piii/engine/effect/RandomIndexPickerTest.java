package ar.edu.utn.frc.tup.piii.engine.effect;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Random;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class RandomIndexPickerTest {

    @Test
    @DisplayName("Seeded picker returns an index within [0, bound)")
    void seeded_returnsIndexWithinBound() {
        RandomPicker picker = new RandomIndexPicker(new Random(42));

        int index = picker.pickIndex(10);

        assertThat(index).isBetween(0, 9);
    }

    @Test
    @DisplayName("Same seed yields reproducible results")
    void sameSeed_isReproducible() {
        int first = new RandomIndexPicker(new Random(42)).pickIndex(10);
        int second = new RandomIndexPicker(new Random(42)).pickIndex(10);

        assertThat(first).isEqualTo(second);
    }

    @Test
    @DisplayName("Default constructor: bound of 1 always returns 0")
    void defaultConstructor_boundOne_returnsZero() {
        RandomPicker picker = new RandomIndexPicker();

        assertThat(picker.pickIndex(1)).isZero();
    }
}
