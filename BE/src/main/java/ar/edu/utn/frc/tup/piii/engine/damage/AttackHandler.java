package ar.edu.utn.frc.tup.piii.engine.damage;

/**
 * One step of the RF-01c attack-resolution pipeline (Chain of Responsibility,
 * RNF-04). Each handler receives the mutable {@link AttackContext}, applies its
 * step's rule, and either lets the chain continue or sets {@code ctx.aborted}
 * to short-circuit it (e.g. step 1 when energy cost is not met).
 *
 * <p>Handlers live in {@code engine.damage.handler} and are wired in order by
 * {@link AttackPipeline} implementations. Adding a new step never requires
 * editing existing handlers (Open/Closed).</p>
 */
@FunctionalInterface
public interface AttackHandler {

    /**
     * Applies this step's rule on the given context, mutating it in place.
     *
     * @param ctx the attack context shared across all steps of the chain
     */
    void handle(AttackContext ctx);
}
