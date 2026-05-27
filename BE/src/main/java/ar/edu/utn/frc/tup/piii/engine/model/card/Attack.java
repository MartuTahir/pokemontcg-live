package ar.edu.utn.frc.tup.piii.engine.model.card;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Immutable definition of a Pokémon attack, as printed on the card.
 *
 * <p>Pure engine domain model (no JPA). The runtime resolution of an attack is
 * handled by the attack pipeline (RF-01c); this type only describes it.</p>
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Attack {

    /** Display name of the attack. */
    private String name;

    /** Required energy, one entry per energy symbol (e.g. {@code ["Fire", "Colorless"]}). */
    private List<String> energyCost;

    /** Base damage printed on the card; {@code null} or 0 when the attack only has an effect. */
    private Integer baseDamage;

    /** Rules text describing extra effects, coin flips or conditions (RF-01c step 7). */
    private String effectText;
}
