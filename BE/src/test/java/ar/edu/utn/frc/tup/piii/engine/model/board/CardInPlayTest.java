package ar.edu.utn.frc.tup.piii.engine.model.board;

import static org.assertj.core.api.Assertions.assertThat;

import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.modifier.ActiveModifier;
import ar.edu.utn.frc.tup.piii.engine.modifier.DisableRetreatModifier;
import ar.edu.utn.frc.tup.piii.engine.modifier.PreventDamageModifier;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class CardInPlayTest {

    @Test
    void testActiveModifiersWiring() {
        CardInPlay card = new CardInPlay();
        assertThat(card.getActiveModifiers()).isNotNull().isEmpty();

        ActiveModifier m1 = new PreventDamageModifier(Player.ONE, 1);
        ActiveModifier m2 = new DisableRetreatModifier(Player.TWO, 0); // already expired

        card.addModifier(m1);
        card.addModifier(m2);

        assertThat(card.getActiveModifiers()).containsExactly(m1, m2);
        assertThat(card.hasModifierOfType(PreventDamageModifier.class)).isTrue();
        assertThat(card.hasModifierOfType(DisableRetreatModifier.class)).isTrue();

        Optional<PreventDamageModifier> found = card.findModifier(PreventDamageModifier.class);
        assertThat(found).isPresent().contains((PreventDamageModifier) m1);

        card.removeExpired();
        assertThat(card.getActiveModifiers()).containsExactly(m1);
        assertThat(card.hasModifierOfType(DisableRetreatModifier.class)).isFalse();
    }
}
