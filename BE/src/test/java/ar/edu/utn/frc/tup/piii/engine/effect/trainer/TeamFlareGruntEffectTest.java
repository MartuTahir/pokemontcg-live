package ar.edu.utn.frc.tup.piii.engine.effect.trainer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

import ar.edu.utn.frc.tup.piii.engine.effect.EffectContext;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.CardType;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Team Flare Grunt (xy1-129): discard an Energy from the opponent's Active. Acts
 * on the opponent of the current player; best-effort discards the first Energy.
 */
class TeamFlareGruntEffectTest {

    private final TeamFlareGruntEffect effect = new TeamFlareGruntEffect();

    @Test
    @DisplayName("xy1-129 — declara su id de carta como clave del registry")
    void cardId_isTeamFlareGrunt() {
        assertThat(effect.cardId()).isEqualTo("xy1-129");
    }

    @Test
    @DisplayName("xy1-129 — descarta una Energía del Activo rival a su pila de descarte")
    void apply_discardsEnergyFromOpponentActive() {
        CardInPlay opponentActive = CardInPlay.builder()
                .card(pokemon("xy1-5"))
                .attachedEnergies(new ArrayList<>(List.of(energy("e1"), energy("e2"))))
                .build();
        PlayerState me = PlayerState.builder().build();
        PlayerState opponent = PlayerState.builder()
                .activePokemon(opponentActive)
                .discardPile(new ArrayList<>())
                .build();

        effect.apply(gameWith(me, opponent), EffectContext.none());

        assertThat(opponentActive.getAttachedEnergies()).extracting(Card::getId)
                .containsExactly("e2"); // first energy discarded
        assertThat(opponent.getDiscardPile()).extracting(Card::getId).containsExactly("e1");
    }

    @Test
    @DisplayName("xy1-129 — Activo rival sin Energías: no-op seguro")
    void apply_isNoOp_whenNoEnergy() {
        CardInPlay opponentActive = CardInPlay.builder()
                .card(pokemon("xy1-5"))
                .attachedEnergies(new ArrayList<>())
                .build();
        PlayerState opponent = PlayerState.builder()
                .activePokemon(opponentActive)
                .discardPile(new ArrayList<>())
                .build();

        effect.apply(gameWith(PlayerState.builder().build(), opponent), EffectContext.none());

        assertThat(opponent.getDiscardPile()).isEmpty();
    }

    @Test
    @DisplayName("xy1-129 — sin Activo rival: no-op seguro")
    void apply_isSafeNoOp_whenNoOpponentActive() {
        PlayerState opponent = PlayerState.builder().discardPile(new ArrayList<>()).build();

        assertThatCode(() ->
                effect.apply(gameWith(PlayerState.builder().build(), opponent), EffectContext.none()))
                .doesNotThrowAnyException();
        assertThat(opponent.getDiscardPile()).isEmpty();
    }

    // ----- helpers -----

    private GameState gameWith(PlayerState current, PlayerState opponent) {
        Map<Player, PlayerState> players = new EnumMap<>(Player.class);
        players.put(Player.ONE, current);
        players.put(Player.TWO, opponent);
        return GameState.builder().players(players).currentPlayer(Player.ONE).build();
    }

    private static Card pokemon(String id) {
        return Card.builder().id(id).type(CardType.POKEMON_BASICO).build();
    }

    private static Card energy(String id) {
        return Card.builder().id(id).type(CardType.ENERGIA_BASICA).build();
    }
}
