package ar.edu.utn.frc.tup.piii.engine.status;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Random;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Verifica el {@link RandomCoinFlipper} de producción. Con un {@link Random}
 * sembrado el resultado es reproducible, así el test no es flaky pese a usar
 * aleatoriedad real.
 */
class RandomCoinFlipperTest {

    @Test
    @DisplayName("flip delega en el Random inyectado y devuelve cara/cruz")
    void flip_withSeededRandom_isReproducible() {
        // Mismo seed → misma secuencia que un Random equivalente: prueba que
        // flip() devuelve exactamente Random.nextBoolean(), sin transformaciones.
        long seed = 42L;
        RandomCoinFlipper flipper = new RandomCoinFlipper(new Random(seed));
        Random reference = new Random(seed);

        for (int i = 0; i < 10; i++) {
            assertThat(flipper.flip()).isEqualTo(reference.nextBoolean());
        }
    }

    @Test
    @DisplayName("el constructor por defecto produce un flipper utilizable")
    void defaultConstructor_producesUsableFlipper() {
        RandomCoinFlipper flipper = new RandomCoinFlipper();

        // No podemos predecir el valor, pero la invocación no debe romper.
        boolean result = flipper.flip();

        assertThat(result == true || result == false).isTrue();
    }
}
