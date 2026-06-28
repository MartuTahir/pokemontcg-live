package ar.edu.utn.frc.tup.piii.engine.effect.ability.passive;

import ar.edu.utn.frc.tup.piii.engine.event.MatchEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import ar.edu.utn.frc.tup.piii.engine.status.CoinFlipper;
import lombok.Builder;
import lombok.Getter;

/**
 * Data carrier passed to every {@link PassiveAbilityHook} invocation.
 *
 * <p>Fields are populated selectively depending on which hook point is firing:
 * {@code damageApplied} and {@code wasKnockedOut} are only meaningful in damage-
 * related hooks; {@code attackerSide}/{@code defenderSide} are populated whenever
 * board iteration is needed (condition gates, sweep). Hooks must null-check fields
 * they don't expect in their trigger context.</p>
 */
@Getter
@Builder
public class PassiveContext {

    /** The Pokémon whose passive is being evaluated (may be attacker or a board card). */
    private final CardInPlay attacker;

    /** The Pokémon receiving the effect (defender in combat, or the target of a condition). */
    private final CardInPlay defender;

    /** HP damage applied to the defender; 0 when not in a damage context. */
    @Builder.Default
    private final int damageApplied = 0;

    /** Whether the defender was knocked out by the damage; only valid post-KO-resolution. */
    @Builder.Default
    private final boolean wasKnockedOut = false;

    /** Coin flipper for hooks that require randomness (e.g. Destiny Burst). */
    private final CoinFlipper coinFlipper;

    /** Event publisher for emitting {@code AbilityTriggeredEvent}. */
    private final MatchEventPublisher eventPublisher;

    /** Board of the player who owns the attacker; {@code null} when not needed. */
    private final PlayerState attackerSide;

    /** Board of the player who owns the defender; {@code null} when not needed. */
    private final PlayerState defenderSide;
}
