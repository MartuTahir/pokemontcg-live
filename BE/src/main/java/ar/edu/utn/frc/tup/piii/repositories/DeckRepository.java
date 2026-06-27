package ar.edu.utn.frc.tup.piii.repositories;

import ar.edu.utn.frc.tup.piii.entities.DeckEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * Spring Data repository for {@link DeckEntity}.
 *
 * <p>The {@link EntityGraph} on the lookups avoids the N+1 problem when
 * mapping decks to the response DTOs: a deck with 60 lines and a lazy
 * collection would trigger 1 query for the deck plus 1 per line for the
 * card join (≈ 62 queries per deck). The graph forces a single SQL with the
 * {@code cards} collection and the {@code card} side of each line eagerly
 * fetched.</p>
 */
@Repository
public interface DeckRepository extends JpaRepository<DeckEntity, Long> {

    @EntityGraph(attributePaths = {"cards", "cards.card"})
    List<DeckEntity> findByUserIdAndDeletedFalse(Long userId);

    @EntityGraph(attributePaths = {"cards", "cards.card"})
    Optional<DeckEntity> findByIdAndUserIdAndDeletedFalse(Long id, Long userId);
}
