package ar.edu.utn.frc.tup.piii.repositories.match;

import ar.edu.utn.frc.tup.piii.entities.match.MatchLogEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

/**
 * Append-only history of match events. Intentionally extends
 * {@link CrudRepository} (not {@code JpaRepository}) and exposes only the two
 * methods consumers need — saving a new entry and reading the chronological
 * history. No delete or update derived methods are declared; the
 * {@code MatchLogRepositoryTest#repositoryContractIsAppendOnly} reflection
 * test guards this contract.
 *
 * <p>{@code CrudRepository#delete} still exists in the inherited surface, but
 * we never call it and code review keeps it out of the service layer.</p>
 */
@Repository
public interface MatchLogRepository extends CrudRepository<MatchLogEntity, Long> {

    List<MatchLogEntity> findByMatchIdOrderBySeqAsc(Long matchId);

    /**
     * Last appended event for a match — used to derive the next monotonic
     * {@code seq} when appending (previous + 1, or 1 for the first event). A
     * read-only lookup; it does not break the append-only contract.
     */
    Optional<MatchLogEntity> findTopByMatchIdOrderBySeqDesc(Long matchId);
}
