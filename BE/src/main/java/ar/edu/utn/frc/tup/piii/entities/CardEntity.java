package ar.edu.utn.frc.tup.piii.entities;

import ar.edu.utn.frc.tup.piii.engine.model.card.CardType;
import ar.edu.utn.frc.tup.piii.engine.model.card.ElementType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Local cache of a pokemontcg.io card (set xy1). Populated by the importer (#15).
 *
 * <p>The {@code id} is the pokemontcg.io identifier (e.g. {@code "xy1-1"}); it is
 * assigned, never generated. Nullable columns (hp, weakness, retreatCost, ...)
 * do not apply to Energy/Trainer cards.</p>
 */
@Entity
@Table(name = "cards")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class CardEntity {

    @Id
    @Column(length = 20)
    @EqualsAndHashCode.Include
    private String id;

    @Column(nullable = false, length = 200)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private CardType type;

    /**
     * Name of the Pokémon this card evolves from ({@code "Charmander"} for
     * Charmeleon), or {@code null} for Basic Pokémon and non-Pokémon cards.
     * Captured at import from the pokemontcg.io {@code evolvesFrom} field so the
     * evolution chain is available to the engine (e.g. Evosoda, xy1-116).
     */
    @Column(name = "evolves_from", length = 200)
    private String evolvesFrom;

    /**
     * Element of the card: a Pokémon's type, or the element a <em>basic</em>
     * Energy card provides ({@code "Fire Energy"} -> {@link ElementType#FIRE}).
     * Null for Trainers and special energies. Derived once at import
     * ({@code PokemonTcgCardMapper}). Stored as the enum name (e.g. {@code FIRE}).
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "element_type", length = 20)
    private ElementType elementType;

    private Integer hp;

    /** Raw {@code attacks} array from the API, serialized as JSON; filled by #15. */
    @Column(name = "attacks_json", columnDefinition = "TEXT")
    private String attacksJson;

    /**
     * Classified abilities for this card, serialized as JSON; populated on import (#503).
     * NULL is a valid DB state for ability-less cards (137 of the 146 XY1 cards).
     * Schema: {@code [{"name":"...","text":"...","abilityType":"ACTIVATED|PASSIVE"}]}.
     */
    @Column(name = "abilities_json", columnDefinition = "TEXT")
    private String abilitiesJson;

    /** Spanish attack names and effect texts from TCGDex, serialized as JSON; filled by #15. */
    @Column(name = "attacks_json_es", columnDefinition = "TEXT")
    private String attacksJsonEs;

    @Enumerated(EnumType.STRING)
    @Column(name = "weakness_type", length = 20)
    private ElementType weaknessType;

    @Enumerated(EnumType.STRING)
    @Column(name = "resistance_type", length = 20)
    private ElementType resistanceType;

    @Column(name = "retreat_cost")
    private Integer retreatCost;

    @Column(name = "image_url", length = 500)
    private String imageUrl;

    @Column(name = "image_url_es", length = 500)
    private String imageUrlEs;

    @Column(name = "set_code", nullable = false, length = 10)
    private String setCode;

    @Column(name = "card_number", length = 10)
    private String cardNumber;
}
