package ar.edu.utn.frc.tup.piii.entities;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Join entity linking a {@link DeckEntity} to a {@link CardEntity} with the
 * number of copies of that card in the deck.
 *
 * <p>Modeled as an explicit entity (not a plain {@code @ManyToMany}) because the
 * association carries the extra {@code quantity} attribute. {@code @MapsId} ties
 * each side of the relationship to a field of the composite key.</p>
 *
 * <p>The per-card copy limits (≤4, unlimited for basic Energy) are NOT enforced
 * here nor as a DB constraint — that is the DeckValidator's job (Fase 3).</p>
 */
@Entity
@Table(name = "deck_cards")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class DeckCardEntity {

    @EmbeddedId
    @EqualsAndHashCode.Include
    private DeckCardId id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("deckId")
    @JoinColumn(name = "deck_id")
    private DeckEntity deck;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("cardId")
    @JoinColumn(name = "card_id")
    private CardEntity card;

    @Column(nullable = false)
    private int quantity;
}
