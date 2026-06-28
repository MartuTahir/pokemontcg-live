package ar.edu.utn.frc.tup.piii.engine.knockout;

import static org.assertj.core.api.Assertions.assertThat;

import ar.edu.utn.frc.tup.piii.engine.model.card.CardType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/**
 * #537 — prize reward per knocked-out card type.
 *
 * <p>XY Rulebook §Prize Cards / Pokémon-EX: a Pokémon-EX (including Mega
 * Evolution-EX) Knocked Out awards 2 Prize cards instead of 1.</p>
 */
class PrizeRewardTest {

    @Test
    @DisplayName("#537 — KO of POKEMON_EX awards 2 prizes")
    void forKnockout_pokemonEx_returnsTwo() {
        assertThat(PrizeReward.forKnockout(CardType.POKEMON_EX)).isEqualTo(2);
    }

    @Test
    @DisplayName("#537 — KO of MEGA_EX awards 2 prizes")
    void forKnockout_megaEx_returnsTwo() {
        assertThat(PrizeReward.forKnockout(CardType.MEGA_EX)).isEqualTo(2);
    }

    @ParameterizedTest
    @EnumSource(value = CardType.class,
            names = {"POKEMON_EX", "MEGA_EX"},
            mode = EnumSource.Mode.EXCLUDE)
    @DisplayName("#537 — every non-EX CardType awards exactly 1 prize")
    void forKnockout_anyOtherType_returnsOne(CardType type) {
        assertThat(PrizeReward.forKnockout(type)).isEqualTo(1);
    }

    @Test
    @DisplayName("#537 — null CardType is rejected loudly (defensive)")
    void forKnockout_null_throws() {
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> PrizeReward.forKnockout(null))
                .isInstanceOf(NullPointerException.class);
    }
}
