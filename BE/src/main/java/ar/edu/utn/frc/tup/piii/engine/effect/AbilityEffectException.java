package ar.edu.utn.frc.tup.piii.engine.effect;

/**
 * Domain failure raised by an ability strategy when its card-specific prerequisites are not met.
 */
public class AbilityEffectException extends RuntimeException {

    public AbilityEffectException(String message) {
        super(message);
    }
}