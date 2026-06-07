package ar.edu.utn.frc.tup.piii.engine.action;

import ar.edu.utn.frc.tup.piii.engine.model.state.Player;

/**
 * Reference to a Pokémon-in-play chosen by a player as the target of an effect
 * (#101): which side of the board plus the {@link BoardPosition} within it.
 * Completes {@code BoardPosition} — which addresses a slot inside one
 * {@code PlayerState} — with the owner needed to pick the side.
 *
 * <p>Pure data, like every action payload: it travels inside a
 * {@code PlayerAction} (transport/deserialization friendly) and is resolved
 * against the current {@code GameState} only when the effect runs. Existence
 * and ownership validation belong to the {@code RuleValidator} (#59), not to
 * the carrier.</p>
 *
 * @param owner    player whose side of the board hosts the target
 * @param position slot within that side (Active or Bench index)
 */
public record TargetRef(Player owner, BoardPosition position) {

    /** References the Active Pokémon of the given side. */
    public static TargetRef active(Player owner) {
        return new TargetRef(owner, BoardPosition.active());
    }

    /** References a Bench slot of the given side by zero-based index. */
    public static TargetRef bench(Player owner, int index) {
        return new TargetRef(owner, BoardPosition.bench(index));
    }
}
