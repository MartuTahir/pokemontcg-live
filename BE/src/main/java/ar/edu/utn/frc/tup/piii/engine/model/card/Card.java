package ar.edu.utn.frc.tup.piii.engine.model.card;

import java.util.List;
import lombok.Builder;
import lombok.EqualsAndHashCode;
import lombok.Getter;

/**
 * Immutable definition of a card inside the Game Engine domain.
 *
 * <p>This is the engine's own model, kept separate from the persistence layer's
 * {@code CardEntity} (architecture.md: the engine must not depend on JPA). The
 * {@code match/} layer maps {@code CardEntity} to this type at the boundary.</p>
 *
 * <p>The runtime instance with mutable state (damage, attached energies,
 * conditions) is {@code CardInPlay}, not this type.</p>
 *
 * <p>Intrinsic state of the card Flyweight (#131): a single canonical instance
 * per {@code id} is shared by reference across the whole game state (hand,
 * deck, discard, prizes, attached energies). Sharing a mutable definition would
 * corrupt every reference, so this type is truly immutable — no setters,
 * {@code final} fields, and a defensively-copied, unmodifiable {@code attacks}
 * list. Energy is attached on {@code CardInPlay}, never by mutating the {@code Card}.</p>
 */
@Getter
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class Card {

    /** pokemontcg.io identifier (e.g. {@code "xy1-1"}). */
    @EqualsAndHashCode.Include
    private final String id;

    private final String name;

    private final CardType type;

    /**
     * Name of the Pokémon this card evolves from, or {@code null} for Basic
     * Pokémon and non-Pokémon cards. Drives evolution-chain rules such as
     * Evosoda (xy1-116), which searches the deck for "a card that evolves from
     * 1 of your Pokémon". Comes from the pokemontcg.io {@code evolvesFrom} field.
     */
    private final String evolvesFrom;

    /**
     * Element of the card: a Pokémon's type, or the element a basic Energy card
     * provides; {@code null} for Trainers and special energies.
     */
    private final ElementType elementType;

    /** Maximum HP; {@code null} for non-Pokémon cards. */
    private final Integer hp;

    /** Element this Pokémon is weak to (x2 damage, RF-01c); {@code null} if none. */
    private final ElementType weaknessType;

    /** Element this Pokémon resists (-20 damage, RF-01c); {@code null} if none. */
    private final ElementType resistanceType;

    /** Energy count required to retreat; {@code null} for non-Pokémon cards. */
    private final Integer retreatCost;

    /** Public image URL from pokemontcg.io (English), used by client-facing match views. */
    private final String imageUrl;

    /** Spanish image URL from TCGDex; null when cardNumber was absent at import time. */
    private final String imageUrlEs;

    /** Attacks printed on the card; empty for non-Pokémon cards. */
    private final List<Attack> attacks;

    /**
     * Abilities printed on the card; always non-null (empty list for non-Pokémon
     * cards and Pokémon without abilities).
     *
     * <p>Intentional divergence from {@code attacks}: {@code attacks} preserves
     * {@code null} to avoid touching 71 test files that use {@code Card.builder()}
     * without the field. {@code abilities} is a new field with no callers that
     * rely on null, so {@code null → List.of()} coercion is safe and makes
     * {@code getAbilities()} always safe to stream/iterate without a null-check
     * (spec R4/R9, design D1).</p>
     */
    private final List<Ability> abilities;

    @Builder
    @SuppressWarnings("PMD.NullAssignment") // null (vs vacío) se preserva a propósito en attacks; ver comentario abajo.
    public Card(String id, String name, CardType type, String evolvesFrom, ElementType elementType,
                Integer hp, ElementType weaknessType, ElementType resistanceType, Integer retreatCost,
                String imageUrl, String imageUrlEs, List<Attack> attacks, List<Ability> abilities) {
        this.id = id;
        this.name = name;
        this.type = type;
        this.evolvesFrom = evolvesFrom;
        this.elementType = elementType;
        this.hp = hp;
        this.weaknessType = weaknessType;
        this.resistanceType = resistanceType;
        this.retreatCost = retreatCost;
        this.imageUrl = imageUrl;
        this.imageUrlEs = imageUrlEs;
        // Defensive copy: a shared Flyweight must not be mutable through the list
        // the caller passed in; getAttacks() returns an unmodifiable view. null is
        // preserved (vs. empty) to keep existing behaviour unchanged.
        this.attacks = attacks == null ? null : List.copyOf(attacks);
        // abilities: null coerced to List.of() (design D1). getAbilities() is always
        // safe to iterate; avoids touching 71 existing Card.builder() call-sites.
        this.abilities = abilities == null ? List.of() : List.copyOf(abilities);
    }
}
