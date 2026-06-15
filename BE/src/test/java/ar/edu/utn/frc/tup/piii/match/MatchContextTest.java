package ar.edu.utn.frc.tup.piii.match;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class MatchContextTest {

    @AfterEach
    void clear() {
        MatchContext.clear();
    }

    @Test
    @DisplayName("set deja el match disponible en current() y require()")
    void set_bindsCurrentAndRequire() {
        MatchContext.set(7L);

        assertThat(MatchContext.current()).contains(7L);
        assertThat(MatchContext.require()).isEqualTo(7L);
    }

    @Test
    @DisplayName("current() es vacío sin binding")
    void current_emptyByDefault() {
        assertThat(MatchContext.current()).isEmpty();
    }

    @Test
    @DisplayName("require() sin binding falla ruidoso")
    void require_withoutBinding_throws() {
        assertThatThrownBy(MatchContext::require).isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("clear() remueve el binding")
    void clear_removesBinding() {
        MatchContext.set(7L);

        MatchContext.clear();

        assertThat(MatchContext.current()).isEmpty();
    }
}
