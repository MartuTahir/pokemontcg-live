package ar.edu.utn.frc.tup.piii.engine.effect.trainer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

import ar.edu.utn.frc.tup.piii.engine.action.TargetRef;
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
 * Super Potion (xy1-128): heals 60 (6 counters) from one of your Pokémon and
 * discards one Energy attached to it, capped at the damage actually present.
 * With a chosen target in the {@link EffectContext} it heals that Pokémon
 * (#101); without one it falls back to the Active.
 */
class SuperPotionEffectTest {

    private final SuperPotionEffect effect = new SuperPotionEffect();

    @Test
    @DisplayName("xy1-128 — declara su id de carta como clave del registry")
    void cardId_isSuperPotion() {
        assertThat(effect.cardId()).isEqualTo("xy1-128");
    }

    @Test
    @DisplayName("xy1-128 — cura 60 (6 contadores) y descarta una energía del Activo")
    void apply_heals60AndDiscardsOneEnergy() {
        CardInPlay active = activeWith(8, new ArrayList<>(List.of(energy("xy1-90"), energy("xy1-91"))));
        PlayerState player = playerWith(active);
        GameState state = gameWith(player);

        effect.apply(state, EffectContext.none());

        assertThat(active.getDamageCounters()).isEqualTo(2); // 8 - 6
        assertThat(active.getAttachedEnergies()).extracting(Card::getId).containsExactly("xy1-91");
        assertThat(player.getDiscardPile()).extracting(Card::getId).containsExactly("xy1-90");
    }

    @Test
    @DisplayName("xy1-128 — el curado se topea al daño presente (no baja de 0)")
    void apply_capsHealingAtDamagePresent() {
        CardInPlay active = activeWith(3, new ArrayList<>(List.of(energy("xy1-90"))));
        PlayerState player = playerWith(active);

        effect.apply(gameWith(player), EffectContext.none());

        assertThat(active.getDamageCounters()).isZero();
    }

    @Test
    @DisplayName("xy1-128 — con 0 de daño pero energía adjunta: igual paga el costo (descarta energía)")
    void apply_stillDiscardsEnergy_whenNoDamage() {
        CardInPlay active = activeWith(0, new ArrayList<>(List.of(energy("xy1-90"))));
        PlayerState player = playerWith(active);

        effect.apply(gameWith(player), EffectContext.none());

        assertThat(active.getDamageCounters()).isZero();
        assertThat(active.getAttachedEnergies()).isEmpty();
        assertThat(player.getDiscardPile()).extracting(Card::getId).containsExactly("xy1-90");
    }

    @Test
    @DisplayName("xy1-128 — sin energías adjuntas: cura pero no descarta nada")
    void apply_healsButDiscardsNothing_whenNoEnergy() {
        CardInPlay active = activeWith(4, new ArrayList<>());
        PlayerState player = playerWith(active);

        effect.apply(gameWith(player), EffectContext.none());

        assertThat(active.getDamageCounters()).isZero();
        assertThat(player.getDiscardPile()).isEmpty();
    }

    @Test
    @DisplayName("xy1-128 — sin Pokémon Activo: no falla (no-op seguro)")
    void apply_isSafeNoOp_whenNoActive() {
        PlayerState player = playerWith(null);

        assertThatCode(() -> effect.apply(gameWith(player), EffectContext.none()))
                .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("xy1-128/#101 — con target de Banca elegido: cura al de la Banca, no al Activo")
    void apply_withBenchTarget_healsBenchedPokemonNotActive() {
        CardInPlay active = activeWith(5, new ArrayList<>());
        CardInPlay benched = activeWith(8, new ArrayList<>(List.of(energy("xy1-92"))));
        PlayerState player = playerWith(active);
        player.getBench().add(benched);
        GameState state = gameWith(player);

        effect.apply(state, EffectContext.of(TargetRef.bench(Player.ONE, 0)));

        assertThat(benched.getDamageCounters()).isEqualTo(2); // 8 - 6
        assertThat(benched.getAttachedEnergies()).isEmpty();
        assertThat(active.getDamageCounters())
                .as("el Activo no se toca cuando hay target explícito (#101)")
                .isEqualTo(5);
        assertThat(player.getDiscardPile()).extracting(Card::getId).containsExactly("xy1-92");
    }

    // ----- helpers -----

    private CardInPlay activeWith(int damageCounters, List<Card> energies) {
        return CardInPlay.builder()
                .card(Card.builder().id("xy1-1").build())
                .damageCounters(damageCounters)
                .attachedEnergies(energies)
                .build();
    }

    private PlayerState playerWith(CardInPlay active) {
        return PlayerState.builder()
                .activePokemon(active)
                .bench(new ArrayList<>())
                .discardPile(new ArrayList<>())
                .build();
    }

    private GameState gameWith(PlayerState current) {
        Map<Player, PlayerState> players = new EnumMap<>(Player.class);
        players.put(Player.ONE, current);
        return GameState.builder().players(players).currentPlayer(Player.ONE).build();
    }

    private Card energy(String id) {
        return Card.builder().id(id).type(CardType.ENERGIA_BASICA).build();
    }
}
