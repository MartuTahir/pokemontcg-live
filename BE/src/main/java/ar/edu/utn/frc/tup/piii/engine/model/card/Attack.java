package ar.edu.utn.frc.tup.piii.engine.model.card;

import java.util.List;
import lombok.Builder;
import lombok.Getter;

/**
 * Immutable definition of a Pokémon attack, as printed on the card.
 *
 * <p>Pure engine domain model (no JPA). The runtime resolution of an attack is
 * handled by the attack pipeline (RF-01c); this type only describes it.</p>
 *
 * <p>Part of the card Flyweight's intrinsic state (#131): instances are shared
 * by reference across the whole game state, so the definition must be truly
 * immutable — no setters, {@code final} fields, and a defensively-copied,
 * unmodifiable {@code energyCost} list.</p>
 */
@Getter
public class Attack {

    /** Display name of the attack (English, canonical id used by the engine). */
    private final String name;

    /** Spanish display name (TCGDex); {@code null} when no localized name exists. */
    private final String nameEs;

    /** Required energy, one entry per symbol (e.g. {@code [FIRE, COLORLESS]}). */
    private final List<ElementType> energyCost;

    /** Base damage printed on the card; {@code null} or 0 when the attack only has an effect. */
    private final Integer baseDamage;

    /** Rules text describing extra effects, coin flips or conditions (RF-01c step 7). */
    private final String effectText;

    @Builder
    @SuppressWarnings("PMD.NullAssignment") // null (vs vacío) se preserva a propósito; ver comentario abajo.
    public Attack(String name, String nameEs, List<ElementType> energyCost, Integer baseDamage,
            String effectText) {
        this.name = name;
        this.nameEs = nameEs;
        // Defensive copy: callers cannot mutate the shared definition through the
        // list they passed in, and getEnergyCost() returns an unmodifiable view.
        // null is preserved (vs. empty) to keep existing behaviour unchanged.
        this.energyCost = energyCost == null ? null : List.copyOf(energyCost);
        this.baseDamage = baseDamage;
        this.effectText = effectText;
    }
}
