package ar.edu.utn.frc.tup.piii.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.io.Serializable;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Composite primary key for {@link DeckCardEntity}: (deck_id, card_id).
 *
 * <p>A composite-key class must be {@link Serializable} and implement
 * value-based equals/hashCode (both fields), since JPA uses it to identify rows.</p>
 */
@Embeddable
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
public class DeckCardId implements Serializable {

    private static final long serialVersionUID = 1L;

    @Column(name = "deck_id")
    private Long deckId;

    @Column(name = "card_id", length = 20)
    private String cardId;
}
