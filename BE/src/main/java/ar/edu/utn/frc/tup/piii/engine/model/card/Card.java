package ar.edu.utn.frc.tup.piii.engine.model.card;

import ar.edu.utn.frc.tup.piii.entities.CardType;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Immutable definition of a card inside the Game Engine domain.
 *
 * <p>This is the engine's own model, kept separate from the persistence layer's
 * {@code CardEntity} (architecture.md: the engine must not depend on JPA). The
 * {@code match/} layer maps {@code CardEntity} to this type at the boundary.</p>
 *
 * <p>The runtime instance with mutable state (damage, attached energies,
 * conditions) is {@code CardInPlay}, not this type.</p>
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class Card {

    /** pokemontcg.io identifier (e.g. {@code "xy1-1"}). */
    @EqualsAndHashCode.Include
    private String id;

    private String name;

    private CardType type;

    /** Energy type of a Pokémon (Fire, Water, ...); {@code null} for Trainers/Energy. */
    private String pokemonType;

    /** Maximum HP; {@code null} for non-Pokémon cards. */
    private Integer hp;

    /** Energy type this Pokémon is weak to (x2 damage, RF-01c); {@code null} if none. */
    private String weaknessType;

    /** Energy type this Pokémon resists (-20 damage, RF-01c); {@code null} if none. */
    private String resistanceType;

    /** Energy count required to retreat; {@code null} for non-Pokémon cards. */
    private Integer retreatCost;

    /** Attacks printed on the card; empty for non-Pokémon cards. */
    private List<Attack> attacks;
}
