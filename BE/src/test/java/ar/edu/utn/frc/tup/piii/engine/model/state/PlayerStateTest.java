package ar.edu.utn.frc.tup.piii.engine.model.state;

import static org.assertj.core.api.Assertions.assertThat;

import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Locks the {@link PlayerState} board contract (RF-05): a freshly built state
 * must expose every zone initialised (never null) so the engine components can
 * read and mutate it without null checks, and the once-per-turn flags must start
 * cleared (RF-01b).
 */
class PlayerStateTest {

    @Test
    @DisplayName("RF-05 — el builder inicializa todas las zonas vacías, nunca null")
    void builder_byDefault_initialisesAllZonesEmpty() {
        PlayerState state = PlayerState.builder().build();

        assertThat(state.getBench()).isEmpty();
        assertThat(state.getHand()).isEmpty();
        assertThat(state.getDeckPile()).isEmpty();
        assertThat(state.getDiscardPile()).isEmpty();
        assertThat(state.getPrizeCards()).isEmpty();
        assertThat(state.getActivePokemon()).isNull();
    }

    @Test
    @DisplayName("RF-01b — los flags de una-vez-por-turno arrancan en false")
    void builder_byDefault_turnFlagsStartCleared() {
        PlayerState state = PlayerState.builder().build();

        assertThat(state.isEnergyAttachedThisTurn()).isFalse();
        assertThat(state.isRetreatedThisTurn()).isFalse();
        assertThat(state.isSupporterPlayedThisTurn()).isFalse();
        assertThat(state.isStadiumPlayedThisTurn()).isFalse();
    }

    @Test
    @DisplayName("RF-05 — el board guarda el Activo y los Premios asignados")
    void builder_whenZonesProvided_storesThem() {
        Card prize = Card.builder().id("xy1-1").build();
        CardInPlay active = CardInPlay.builder()
                .card(Card.builder().id("xy1-2").build())
                .build();

        PlayerState state = PlayerState.builder()
                .activePokemon(active)
                .build();
        state.getPrizeCards().add(prize);

        assertThat(state.getActivePokemon()).isSameAs(active);
        assertThat(state.getPrizeCards()).containsExactly(prize);
    }
}
