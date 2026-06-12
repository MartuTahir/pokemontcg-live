package ar.edu.utn.frc.tup.piii.engine.effect;

/**
 * Null Object (RNF-04) for attacks with no effect text beyond their printed
 * damage. Inherits every no-op default of {@link AttackEffectStrategy}, so the
 * RF-01c handlers can always delegate unconditionally — no
 * {@code if (strategy != null)} branches anywhere in the pipeline.
 *
 * <p>Stateless, hence shared through {@link #INSTANCE}; the
 * {@link AttackEffectRegistry} returns it for every unregistered attack.</p>
 */
public final class NoEffect implements AttackEffectStrategy {

    /** Shared stateless instance handed out by the registry. */
    public static final NoEffect INSTANCE = new NoEffect();

    private NoEffect() {
        // Use INSTANCE: one empty strategy is enough for the whole engine.
    }
}
