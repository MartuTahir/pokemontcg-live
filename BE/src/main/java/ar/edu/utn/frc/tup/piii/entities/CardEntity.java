package ar.edu.utn.frc.tup.piii.entities;

import ar.edu.utn.frc.tup.piii.engine.model.card.CardType;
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

    /** Energy type of a Pokémon (Fire, Water, Grass, ...); null for Trainers/Energy. */
    @Column(name = "pokemon_type", length = 20)
    private String pokemonType;

    private Integer hp;

    /** Raw {@code attacks} array from the API, serialized as JSON; filled by #15. */
    @Column(name = "attacks_json", columnDefinition = "TEXT")
    private String attacksJson;

    @Column(name = "weakness_type", length = 20)
    private String weaknessType;

    @Column(name = "resistance_type", length = 20)
    private String resistanceType;

    @Column(name = "retreat_cost")
    private Integer retreatCost;

    @Column(name = "image_url", length = 500)
    private String imageUrl;

    @Column(name = "set_code", nullable = false, length = 10)
    private String setCode;

    @Column(name = "card_number", length = 10)
    private String cardNumber;
}
