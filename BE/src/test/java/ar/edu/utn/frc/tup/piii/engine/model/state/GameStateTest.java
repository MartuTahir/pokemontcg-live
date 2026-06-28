package ar.edu.utn.frc.tup.piii.engine.model.state;

import static org.assertj.core.api.Assertions.assertThat;

import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.CardType;
import java.util.EnumMap;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Locks the {@link GameState} aggregate-root contract for the per-player board
 * (RF-05): the players map must be initialised (never null) and the opponent's
 * board must be reachable through {@link Player#opponent()}, the symmetric access
 * every engine component relies on.
 */
class GameStateTest {

    @Test
    @DisplayName("RF-05 — el builder inicializa el mapa de jugadores vacío, nunca null")
    void builder_byDefault_initialisesPlayersMapEmpty() {
        GameState state = GameState.builder().build();

        assertThat(state.getPlayers()).isEmpty();
        assertThat(state.getSharedField()).isNull();
    }

    @Test
    @DisplayName("RF-05 — expone el board propio y el del oponente vía Player.opponent()")
    void players_indexedByPlayer_resolveSelfAndOpponent() {
        PlayerState one = PlayerState.builder().build();
        PlayerState two = PlayerState.builder().build();
        Map<Player, PlayerState> players = new EnumMap<>(Player.class);
        players.put(Player.ONE, one);
        players.put(Player.TWO, two);

        GameState state = GameState.builder().players(players).build();

        assertThat(state.getPlayers().get(Player.ONE)).isSameAs(one);
        assertThat(state.getPlayers().get(Player.ONE.opponent())).isSameAs(two);
    }

    @Test
    @DisplayName("#505 — pendingTriggerKind defaults to null (backward compat with #464 attack flows)")
    void pendingTriggerKindDefaultsToNull() {
        GameState state = GameState.builder().build();

        assertThat(state.getPendingTriggerKind()).isNull();
    }

    @Test
    @DisplayName("#505 — pendingTriggerSource defaults to null")
    void pendingTriggerSourceDefaultsToNull() {
        GameState state = GameState.builder().build();

        assertThat(state.getPendingTriggerSource()).isNull();
    }

    @Test
    @DisplayName("RF-02 — el Estadio activo se guarda en el campo compartido junto a su dueño")
    void sharedField_whenSet_storesCardAndOwner() {
        Card stadium = Card.builder()
                .id("xy1-117")
                .type(CardType.ENTRENADOR_ESTADIO)
                .build();
        StadiumInPlay inPlay = StadiumInPlay.builder()
                .card(stadium)
                .owner(Player.TWO)
                .build();

        GameState state = GameState.builder().sharedField(inPlay).build();

        assertThat(state.getSharedField().getCard()).isSameAs(stadium);
        assertThat(state.getSharedField().getOwner())
                .as("el estado compartido registra quién colocó el Estadio (#100)")
                .isEqualTo(Player.TWO);
    }
}
