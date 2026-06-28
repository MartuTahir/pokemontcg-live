package ar.edu.utn.frc.tup.piii.engine.model.state;

/**
 * Discriminates which subsystem set a pending interactive state (#505).
 *
 * <p>{@link #ATTACK} — the attack pipeline (DefaultAttackProcessor) triggered the pause;
 * used by all pre-existing pause paths from issue #464 (deck search, forced switch, etc.).
 * {@code null} is treated as {@code ATTACK} for backward compatibility with game-state
 * snapshots created before this enum was introduced.</p>
 *
 * <p>{@link #ABILITY} — an activated ability strategy (e.g. Inkay's Upside-Down Evolution)
 * triggered the pause. Resolution must return to the MAIN phase instead of ending the turn.</p>
 */
public enum TriggerKind {
    ATTACK,
    ABILITY
}
