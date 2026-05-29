package ar.edu.utn.frc.tup.piii.services.specs;

import ar.edu.utn.frc.tup.piii.entities.CardEntity;
import ar.edu.utn.frc.tup.piii.engine.model.card.CardType;
import org.springframework.data.jpa.domain.Specification;

/**
 * Composable predicates for querying {@link CardEntity}. Each method returns a
 * {@link Specification} that contributes one clause of the WHERE; chained with
 * {@code Specification.where(a).and(b)} they form the final dynamic query.
 *
 * <p>Returning {@code null} from a Specification is interpreted by Spring Data
 * as "no clause" — the canonical way to make a filter optional.</p>
 */
public final class CardSpecifications {

    private CardSpecifications() {
        // utility class
    }

    public static Specification<CardEntity> hasSetCode(String setCode) {
        if (setCode == null || setCode.isBlank()) {
            return null;
        }
        return (root, query, cb) -> cb.equal(root.get("setCode"), setCode);
    }

    public static Specification<CardEntity> hasType(CardType type) {
        if (type == null) {
            return null;
        }
        return (root, query, cb) -> cb.equal(root.get("type"), type);
    }
}
