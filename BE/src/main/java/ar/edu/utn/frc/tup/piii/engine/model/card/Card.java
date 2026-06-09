package ar.edu.utn.frc.tup.piii.engine.model.card;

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

    /**
     * Name of the Pokémon this card evolves from, or {@code null} for Basic
     * Pokémon and non-Pokémon cards. Drives evolution-chain rules such as
     * Evosoda (xy1-116), which searches the deck for "a card that evolves from
     * 1 of your Pokémon". Comes from the pokemontcg.io {@code evolvesFrom} field.
     */
    private String evolvesFrom;

    /**
     * Element of the card: a Pokémon's type, or the element a basic Energy card
     * provides; {@code null} for Trainers and special energies.
     */
    private ElementType elementType;

    /** Maximum HP; {@code null} for non-Pokémon cards. */
    private Integer hp;

    /** Element this Pokémon is weak to (x2 damage, RF-01c); {@code null} if none. */
    private ElementType weaknessType;

    /** Element this Pokémon resists (-20 damage, RF-01c); {@code null} if none. */
    private ElementType resistanceType;

    /** Energy count required to retreat; {@code null} for non-Pokémon cards. */
    private Integer retreatCost;

    /** Attacks printed on the card; empty for non-Pokémon cards. */
    private List<Attack> attacks;
}
