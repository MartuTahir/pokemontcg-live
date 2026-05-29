package ar.edu.utn.frc.tup.piii.engine.effect;

import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;

/**
 * Strategy (RNF-04) that encapsulates the side effect of a Trainer card
 * (Objeto, Partidario, Estadio, Herramienta, AS Táctico) or of an attack's
 * effect text (RF-01c step 7). One implementation per card or attack effect.
 *
 * <p>The engine selects the right strategy through an external registry keyed
 * by card or attack identifier, so adding a new card means adding a new
 * implementation — never modifying the engine (Open/Closed Principle).</p>
 *
 * <p>Implementations must read the actor and any required targets from the
 * given {@link GameState} (e.g. {@code state.getCurrentPlayer()}), keeping
 * this interface a single, focused contract (Interface Segregation).</p>
 */
public interface EffectStrategy {

    /**
     * Applies this strategy's effect to the current match state.
     *
     * @param state current match state, mutated in place
     */
    void apply(GameState state);
}
