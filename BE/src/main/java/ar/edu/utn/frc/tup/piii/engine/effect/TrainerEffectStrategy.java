package ar.edu.utn.frc.tup.piii.engine.effect;

import ar.edu.utn.frc.tup.piii.engine.action.ValidationResult;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;

/**
 * An {@link EffectStrategy} that knows which card it implements, so a
 * {@link TrainerEffectRegistry} can index it by identifier (RF-02 Strategy + Registry).
 *
 * <p>Self-describing on purpose: adding a Trainer card means adding one
 * implementation that declares its own {@link #cardId()} — the registry collects
 * it without any central table to edit, honouring the Open/Closed Principle.</p>
 */
public interface TrainerEffectStrategy extends EffectStrategy {

    /**
     * @return the pokemontcg.io identifier of the card this strategy implements
     *         (e.g. {@code "xy1-122"}); used as the registry key.
     */
    String cardId();

    /**
     * Hook de pre-condición específica de la carta (#535). Se invoca desde
     * {@code PlayTrainerRuleValidator} después de validar el subtipo (Partidario /
     * Estadio / Objeto / Herramienta) y antes de ejecutar el efecto, así un efecto
     * con elección de target puede rechazar combinaciones que dejarían el juego
     * en un estado irresoluble — por ejemplo: mandar el Activo propio al mazo
     * sin tener Banca disponible para promover un reemplazo.
     *
     * <p>El default es {@link ValidationResult#ok()}: la mayoría de las cartas
     * no tienen restricciones que dependan del contenido del {@link EffectContext},
     * así que delegan en las reglas genéricas. Sólo las que sí las tengan
     * sobreescriben este método.</p>
     */
    default ValidationResult validate(GameState state, EffectContext context) {
        return ValidationResult.ok();
    }
}
