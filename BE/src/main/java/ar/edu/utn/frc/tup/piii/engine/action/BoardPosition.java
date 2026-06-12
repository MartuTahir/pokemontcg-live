package ar.edu.utn.frc.tup.piii.engine.action;

/**
 * Address of a Pokémon-in-play slot within a {@code PlayerState}: the Active
 * spot or a specific bench index (RF-05). Carrying a position instead of a
 * {@code CardInPlay} reference keeps {@code PlayerAction} payloads pure data
 * (suitable for transport/deserialization) — the {@code RuleValidator} resolves
 * the actual slot against the current {@code GameState}.
 *
 * @param slot        which zone the target lives in
 * @param benchIndex  zero-based index in the Bench when {@code slot} is
 *                    {@link Slot#BENCH}; ignored (and conventionally {@code -1})
 *                    when {@code slot} is {@link Slot#ACTIVE}
 */
public record BoardPosition(Slot slot, int benchIndex) {

    /** Zones that can host a Pokémon-in-play on a player's side of the board. */
    public enum Slot { ACTIVE, BENCH }

    /** Addresses the Active spot. */
    public static BoardPosition active() {
        return new BoardPosition(Slot.ACTIVE, -1);
    }

    /** Addresses a Bench slot by zero-based index. */
    public static BoardPosition bench(int index) {
        return new BoardPosition(Slot.BENCH, index);
    }
}
