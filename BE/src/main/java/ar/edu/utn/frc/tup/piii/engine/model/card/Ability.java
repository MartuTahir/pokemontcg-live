package ar.edu.utn.frc.tup.piii.engine.model.card;

import lombok.Builder;
import lombok.Getter;

/**
 * Immutable definition of a Pokémon ability, as printed on the card.
 *
 * <p>Part of the card Flyweight's intrinsic state (#131): instances are shared
 * by reference across the whole game state, so this type must be truly
 * immutable — no setters, {@code final} fields. All current fields
 * ({@code name}, {@code text}, {@code abilityType}) are immutable scalars,
 * which also future-proofs the class if a list of cost symbols is ever added
 * in follow-up issues.</p>
 *
 * <p>Ability execution is deferred to #504. This class intentionally carries
 * no behaviour beyond the card definition.</p>
 */
@Getter
public class Ability {

    /** English ability name as printed on the card (canonical id for the engine). */
    private final String name;

    /** Rules text describing the ability effect (English). */
    private final String text;

    /** Whether the ability is activated by the player or always-on passive. */
    private final AbilityType abilityType;

    @Builder
    public Ability(String name, String text, AbilityType abilityType) {
        this.name = name;
        this.text = text;
        this.abilityType = abilityType;
    }
}
