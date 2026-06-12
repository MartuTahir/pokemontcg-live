package ar.edu.utn.frc.tup.piii.engine.action;

/**
 * Outcome of validating a {@link PlayerAction} against the current game state.
 *
 * <p>When invalid, {@code errorMessage} must be clear and actionable (RNF-06),
 * e.g. {@code "No puedes atacar: te falta 1 Energía de Fuego para este ataque."}.</p>
 *
 * @param valid        whether the action is allowed
 * @param errorMessage user-facing reason when invalid; {@code null} when valid
 */
public record ValidationResult(boolean valid, String errorMessage) {

    /**
     * @return a successful validation result
     */
    public static ValidationResult ok() {
        return new ValidationResult(true, null);
    }

    /**
     * @param errorMessage the actionable reason the action is rejected (RNF-06)
     * @return a failed validation result carrying the message
     */
    public static ValidationResult invalid(String errorMessage) {
        return new ValidationResult(false, errorMessage);
    }
}
