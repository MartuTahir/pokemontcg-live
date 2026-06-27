package ar.edu.utn.frc.tup.piii.engine.status;

import static org.assertj.core.api.Assertions.assertThat;

import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import ar.edu.utn.frc.tup.piii.engine.model.status.StatusCondition;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Cubre las reglas RF-01e del {@link DefaultStatusEffectManager}: compatibilidad
 * de condiciones en {@code apply}, el procesamiento entre turnos en el orden fijo
 * {@code ENVENENADO -> QUEMADO -> DORMIDO -> PARALIZADO}, y la limpieza al
 * retirar/evolucionar ({@code clear}).
 *
 * <p>La moneda se inyecta como un {@link ScriptedCoinFlipper} determinista
 * ({@code true} = cara, {@code false} = cruz) para que cada rama sea verificable.
 * Cuando un test no espera ningún lanzamiento, el flipper queda vacío y rompe si
 * alguien lo invoca — así probamos que {@code ENVENENADO} no usa moneda.</p>
 */
class DefaultStatusEffectManagerTest {

    // ===== apply — compatibilidad (RF-01e) =====

    @Test
    @DisplayName("RF-01e — las 3 excluyentes: la más reciente reemplaza a la anterior")
    void apply_whenExclusiveAlreadyPresent_replacesIt() {
        DefaultStatusEffectManager manager = managerWithNoFlips();
        CardInPlay pokemon = pokemonWith(StatusCondition.DORMIDO);

        manager.apply(pokemon, StatusCondition.PARALIZADO);

        assertThat(pokemon.getConditions())
                .containsExactly(StatusCondition.PARALIZADO);
    }

    @Test
    @DisplayName("RF-01e — CONFUNDIDO reemplaza a PARALIZADO (par excluyente alterno)")
    void apply_whenConfusedOverParalyzed_replacesIt() {
        DefaultStatusEffectManager manager = managerWithNoFlips();
        CardInPlay pokemon = pokemonWith(StatusCondition.PARALIZADO);

        manager.apply(pokemon, StatusCondition.CONFUNDIDO);

        assertThat(pokemon.getConditions())
                .containsExactly(StatusCondition.CONFUNDIDO);
    }

    @Test
    @DisplayName("RF-01e — QUEMADO + ENVENENADO + PARALIZADO coexisten")
    void apply_whenIndependentAndExclusiveMixed_allCoexist() {
        DefaultStatusEffectManager manager = managerWithNoFlips();
        CardInPlay pokemon = pokemonWith();

        manager.apply(pokemon, StatusCondition.QUEMADO);
        manager.apply(pokemon, StatusCondition.ENVENENADO);
        manager.apply(pokemon, StatusCondition.PARALIZADO);

        assertThat(pokemon.getConditions())
                .containsExactlyInAnyOrder(
                        StatusCondition.QUEMADO,
                        StatusCondition.ENVENENADO,
                        StatusCondition.PARALIZADO);
    }

    @Test
    @DisplayName("RF-01e — aplicar una excluyente no toca a QUEMADO/ENVENENADO ya presentes")
    void apply_whenExclusiveAddedOverIndependents_keepsIndependents() {
        DefaultStatusEffectManager manager = managerWithNoFlips();
        CardInPlay pokemon = pokemonWith(StatusCondition.QUEMADO, StatusCondition.ENVENENADO);

        manager.apply(pokemon, StatusCondition.DORMIDO);

        assertThat(pokemon.getConditions())
                .containsExactlyInAnyOrder(
                        StatusCondition.QUEMADO,
                        StatusCondition.ENVENENADO,
                        StatusCondition.DORMIDO);
    }

    @Test
    @DisplayName("RF-01e — apply es no-op si la condición ya está presente (no duplica)")
    void apply_whenConditionAlreadyPresent_isNoOp() {
        DefaultStatusEffectManager manager = managerWithNoFlips();
        CardInPlay pokemon = pokemonWith(StatusCondition.QUEMADO);

        manager.apply(pokemon, StatusCondition.QUEMADO);

        assertThat(pokemon.getConditions())
                .containsExactly(StatusCondition.QUEMADO);
    }

    // ===== processBetweenTurns — efectos con moneda (RF-01e) =====

    @Test
    @DisplayName("RF-01e — ENVENENADO: 1 contador de daño automático, sin lanzar moneda")
    void processBetweenTurns_whenPoisoned_addsOneCounterWithoutCoin() {
        DefaultStatusEffectManager manager = managerWithNoFlips(); // rompe si se lanza moneda
        CardInPlay pokemon = pokemonWith(StatusCondition.ENVENENADO);

        manager.processBetweenTurns(gameWith(pokemon, null));

        assertThat(pokemon.getDamageCounters()).isEqualTo(1);
        assertThat(pokemon.getConditions()).containsExactly(StatusCondition.ENVENENADO);
    }

    @Test
    @DisplayName("RF-01e — QUEMADO con cruz: 2 contadores de daño")
    void processBetweenTurns_whenBurnedAndTails_addsTwoCounters() {
        DefaultStatusEffectManager manager = managerWith(false); // cruz
        CardInPlay pokemon = pokemonWith(StatusCondition.QUEMADO);

        manager.processBetweenTurns(gameWith(pokemon, null));

        assertThat(pokemon.getDamageCounters()).isEqualTo(2);
    }

    @Test
    @DisplayName("RF-01e — QUEMADO con cara: no aplica daño")
    void processBetweenTurns_whenBurnedAndHeads_addsNoDamage() {
        DefaultStatusEffectManager manager = managerWith(true); // cara
        CardInPlay pokemon = pokemonWith(StatusCondition.QUEMADO);

        manager.processBetweenTurns(gameWith(pokemon, null));

        assertThat(pokemon.getDamageCounters()).isZero();
    }

    @Test
    @DisplayName("RF-01e — DORMIDO con cara: se despierta (se remueve la condición)")
    void processBetweenTurns_whenAsleepAndHeads_wakesUp() {
        DefaultStatusEffectManager manager = managerWith(true); // cara
        CardInPlay pokemon = pokemonWith(StatusCondition.DORMIDO);

        manager.processBetweenTurns(gameWith(pokemon, null));

        assertThat(pokemon.getConditions()).doesNotContain(StatusCondition.DORMIDO);
    }

    @Test
    @DisplayName("RF-01e — DORMIDO con cruz: sigue dormido")
    void processBetweenTurns_whenAsleepAndTails_staysAsleep() {
        DefaultStatusEffectManager manager = managerWith(false); // cruz
        CardInPlay pokemon = pokemonWith(StatusCondition.DORMIDO);

        manager.processBetweenTurns(gameWith(pokemon, null));

        assertThat(pokemon.getConditions()).containsExactly(StatusCondition.DORMIDO);
    }

    @Test
    @DisplayName("RF-01e — PARALIZADO se cura automáticamente al final del turno (sin moneda)")
    void processBetweenTurns_whenParalyzed_isCuredAutomatically() {
        DefaultStatusEffectManager manager = managerWithNoFlips(); // rompe si se lanza moneda
        CardInPlay pokemon = pokemonWith(StatusCondition.PARALIZADO);

        manager.processBetweenTurns(gameWith(pokemon, null));

        assertThat(pokemon.getConditions()).isEmpty();
    }

    @Test
    @DisplayName("RF-01e — PARALIZADO del rival no se cura al cierre del turno atacante")
    void processBetweenTurns_whenOpponentIsParalyzed_isNotCuredBeforeTheirTurn() {
        DefaultStatusEffectManager manager = managerWithNoFlips();
        CardInPlay attacker = pokemonWith();
        CardInPlay opponent = pokemonWith(StatusCondition.PARALIZADO);

        manager.processBetweenTurns(gameWith(attacker, opponent));

        assertThat(opponent.getConditions()).containsExactly(StatusCondition.PARALIZADO);
    }

    // ===== processBetweenTurns — orden de procesamiento (RF-01e) =====

    @Test
    @DisplayName("RF-01e — orden fijo: QUEMADO consume la moneda antes que DORMIDO")
    void processBetweenTurns_processesBurnBeforeSleep() {
        // Secuencia [cruz, cara]: si el orden es correcto, QUEMADO toma 'cruz'
        // (→ 2 de daño) y DORMIDO toma 'cara' (→ se despierta). Si estuviera
        // invertido, DORMIDO tomaría 'cruz' (sigue dormido) y QUEMADO 'cara' (0 daño).
        DefaultStatusEffectManager manager = managerWith(false, true);
        CardInPlay pokemon = pokemonWith(StatusCondition.QUEMADO, StatusCondition.DORMIDO);

        manager.processBetweenTurns(gameWith(pokemon, null));

        assertThat(pokemon.getDamageCounters()).isEqualTo(2);
        assertThat(pokemon.getConditions()).containsExactly(StatusCondition.QUEMADO);
    }

    @Test
    @DisplayName("RF-01e — coexistencia ENVENENADO + QUEMADO + PARALIZADO procesadas en un turno")
    void processBetweenTurns_whenPoisonedBurnedAndParalyzed_appliesAllInOrder() {
        DefaultStatusEffectManager manager = managerWith(false); // QUEMADO: cruz
        CardInPlay pokemon = pokemonWith(
                StatusCondition.ENVENENADO,
                StatusCondition.QUEMADO,
                StatusCondition.PARALIZADO);

        manager.processBetweenTurns(gameWith(pokemon, null));

        assertThat(pokemon.getDamageCounters()).isEqualTo(3); // 1 veneno + 2 quemadura
        assertThat(pokemon.getConditions())
                .containsExactlyInAnyOrder(StatusCondition.ENVENENADO, StatusCondition.QUEMADO);
    }

    @Test
    @DisplayName("RF-01e — procesa el Activo de AMBOS jugadores")
    void processBetweenTurns_processesBothActivePokemon() {
        DefaultStatusEffectManager manager = managerWithNoFlips();
        CardInPlay one = pokemonWith(StatusCondition.ENVENENADO);
        CardInPlay two = pokemonWith(StatusCondition.ENVENENADO);

        manager.processBetweenTurns(gameWith(one, two));

        assertThat(one.getDamageCounters()).isEqualTo(1);
        assertThat(two.getDamageCounters()).isEqualTo(1);
    }

    @Test
    @DisplayName("RF-01e — un jugador sin Pokémon Activo no rompe el procesamiento")
    void processBetweenTurns_whenNoActivePokemon_isSkipped() {
        DefaultStatusEffectManager manager = managerWithNoFlips();
        CardInPlay one = pokemonWith(StatusCondition.ENVENENADO);

        // gameWith(one, null) → el jugador TWO tiene activePokemon == null
        manager.processBetweenTurns(gameWith(one, null));

        assertThat(one.getDamageCounters()).isEqualTo(1);
    }

    // ===== clear — limpieza al retirar/evolucionar (RF-01e) =====

    @Test
    @DisplayName("RF-01e — clear elimina TODAS las condiciones (retiro a Banca / evolución)")
    void clear_removesAllConditions() {
        DefaultStatusEffectManager manager = managerWithNoFlips();
        CardInPlay pokemon = pokemonWith(
                StatusCondition.QUEMADO,
                StatusCondition.ENVENENADO,
                StatusCondition.DORMIDO);

        manager.clear(pokemon);

        assertThat(pokemon.getConditions()).isEmpty();
    }

    // ===== helpers =====

    private DefaultStatusEffectManager managerWith(boolean... flips) {
        return new DefaultStatusEffectManager(new ScriptedCoinFlipper(flips));
    }

    /** Manager cuya moneda rompe si se la lanza: prueba que el efecto no usa moneda. */
    private DefaultStatusEffectManager managerWithNoFlips() {
        return new DefaultStatusEffectManager(new ScriptedCoinFlipper());
    }

    private CardInPlay pokemonWith(StatusCondition... conditions) {
        return CardInPlay.builder()
                .conditions(new ArrayList<>(List.of(conditions)))
                .build();
    }

    private GameState gameWith(CardInPlay activeOne, CardInPlay activeTwo) {
        Map<Player, PlayerState> players = new EnumMap<>(Player.class);
        players.put(Player.ONE, PlayerState.builder().activePokemon(activeOne).build());
        players.put(Player.TWO, PlayerState.builder().activePokemon(activeTwo).build());
        return GameState.builder().currentPlayer(Player.ONE).players(players).build();
    }

    /**
     * {@link CoinFlipper} determinista: devuelve una secuencia fija de cara/cruz.
     * Rompe con {@link NoSuchElementException} si se la invoca más veces de las
     * scripteadas, lo que permite afirmar que un efecto no lanzó moneda.
     */
    private static final class ScriptedCoinFlipper implements CoinFlipper {

        private final Deque<Boolean> results = new ArrayDeque<>();

        private ScriptedCoinFlipper(boolean... flips) {
            for (boolean flip : flips) {
                results.addLast(flip);
            }
        }

        @Override
        public boolean flip() {
            if (results.isEmpty()) {
                throw new NoSuchElementException("Lanzamiento de moneda inesperado");
            }
            return results.removeFirst();
        }
    }
}
