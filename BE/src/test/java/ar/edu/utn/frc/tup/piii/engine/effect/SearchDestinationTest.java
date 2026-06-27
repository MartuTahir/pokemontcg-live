package ar.edu.utn.frc.tup.piii.engine.effect;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/**
 * Contract lock for {@link SearchDestination}: enum must expose the EVOLVE_FROM_DECK variant (#505).
 */
class SearchDestinationTest {

    @Test
    void evolveFromDeckVariantExists() {
        assertThat(SearchDestination.EVOLVE_FROM_DECK).isNotNull();
    }
}
