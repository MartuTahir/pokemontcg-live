package ar.edu.utn.frc.tup.piii.engine.status;

import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import ar.edu.utn.frc.tup.piii.engine.model.status.StatusCondition;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Default {@link StatusEffectManager}, encoding the RF-01e compatibility and
 * between-turns rules.
 *
 * <p>Plain POJO with constructor injection — the engine must not depend on
 * Spring stereotypes ({@code EngineIsolationArchTest}), so the {@link CoinFlipper}
 * is wired in by whoever assembles the engine (a {@code @Configuration} bean in
 * the adapter layer in production, a scripted double in tests).</p>
 *
 * <h2>Compatibility (RF-01e)</h2>
 * <ul>
 *   <li>{@code DORMIDO}, {@code CONFUNDIDO}, {@code PARALIZADO} are mutually
 *       exclusive — applying one removes any other already present.</li>
 *   <li>{@code QUEMADO} and {@code ENVENENADO} are independent and coexist with
 *       each other and with any exclusive condition.</li>
 *   <li>{@link #apply} is a no-op when the condition is already present.</li>
 * </ul>
 *
 * <h2>Between-turns processing (fixed RF-01e order)</h2>
 * <ol>
 *   <li>{@code ENVENENADO} — 1 damage counter, no coin flip.</li>
 *   <li>{@code QUEMADO} — coin flip; tails inflicts 2 damage counters.</li>
 *   <li>{@code DORMIDO} — coin flip; heads wakes the Pokémon up.</li>
 *   <li>{@code PARALIZADO} — cured automatically (it is removed at the end of the
 *       turn it was applied; that end-of-turn moment is exactly this phase).</li>
 * </ol>
 *
 * <p>Mutates the board (damage counters, condition lists) but leaves Knock Out
 * and victory resolution to the {@code TurnManager}, which runs right after this
 * phase. Coverage target ≥ 90% (architecture.md).</p>
 */
public class DefaultStatusEffectManager implements StatusEffectManager {

    /** Each damage counter equals 10 HP (RF-01c/RF-01d). */
    private static final int POISON_DAMAGE_COUNTERS = 1;
    private static final int BURN_DAMAGE_COUNTERS = 2;

    /** The mutually exclusive trio (RF-01e): a new one replaces any present. */
    private static final Set<StatusCondition> EXCLUSIVE = EnumSet.of(
            StatusCondition.DORMIDO,
            StatusCondition.CONFUNDIDO,
            StatusCondition.PARALIZADO);

    private final CoinFlipper coinFlipper;

    /**
     * @param coinFlipper the randomness source for QUEMADO/DORMIDO resolution;
     *                    inject a deterministic double in tests
     */
    public DefaultStatusEffectManager(CoinFlipper coinFlipper) {
        this.coinFlipper = coinFlipper;
    }

    @Override
    public void apply(CardInPlay target, StatusCondition condition) {
        List<StatusCondition> conditions = target.getConditions();
        if (conditions.contains(condition)) {
            return; // RF-01e: applying an already-present condition is a no-op.
        }
        if (EXCLUSIVE.contains(condition)) {
            // RF-01e: the most recent exclusive condition replaces the previous.
            conditions.removeIf(EXCLUSIVE::contains);
        }
        conditions.add(condition);
    }

    @Override
    public void processBetweenTurns(GameState state) {
        // EnumMap iteration is Player-ordered (ONE, TWO) → deterministic for tests.
        for (PlayerState playerState : state.getPlayers().values()) {
            CardInPlay active = playerState.getActivePokemon();
            if (active != null) {
                processConditions(active);
            }
        }
        PlayerState endingTurnPlayer = state.getPlayers().get(state.getCurrentPlayer());
        if (endingTurnPlayer != null && endingTurnPlayer.getActivePokemon() != null) {
            endingTurnPlayer.getActivePokemon().getConditions().remove(StatusCondition.PARALIZADO);
        }
    }

    @Override
    public void clear(CardInPlay target) {
        target.getConditions().clear();
    }

    /**
     * Applies the between-turns effect of every active condition on a single
     * Pokémon, in the fixed RF-01e order. Each branch reads the live condition
     * list so a wake-up earlier in the sequence is visible to later checks.
     */
    private void processConditions(CardInPlay pokemon) {
        List<StatusCondition> conditions = pokemon.getConditions();

        // 1. ENVENENADO — automatic damage, no coin flip.
        if (conditions.contains(StatusCondition.ENVENENADO)) {
            addDamageCounters(pokemon, POISON_DAMAGE_COUNTERS);
        }

        // 2. QUEMADO — tails inflicts 2 damage counters.
        if (conditions.contains(StatusCondition.QUEMADO) && !coinFlipper.flip()) {
            addDamageCounters(pokemon, BURN_DAMAGE_COUNTERS);
        }

        // 3. DORMIDO — heads wakes the Pokémon up, tails keeps it asleep.
        if (conditions.contains(StatusCondition.DORMIDO) && coinFlipper.flip()) {
            conditions.remove(StatusCondition.DORMIDO);
        }

        // 4. PARALIZADO is removed by processBetweenTurns only for the player
        // whose full turn just ended. This prevents curing it immediately after
        // it was applied by the opponent's attack.
    }

    private void addDamageCounters(CardInPlay pokemon, int counters) {
        pokemon.setDamageCounters(pokemon.getDamageCounters() + counters);
    }
}
