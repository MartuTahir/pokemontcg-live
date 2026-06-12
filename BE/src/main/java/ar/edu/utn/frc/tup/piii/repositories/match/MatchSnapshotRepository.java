package ar.edu.utn.frc.tup.piii.repositories.match;

import ar.edu.utn.frc.tup.piii.entities.match.MatchSnapshotEntity;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface MatchSnapshotRepository extends JpaRepository<MatchSnapshotEntity, Long> {

    /**
     * Reconstruction read — returns the freshest snapshot for a match.
     * Ordering is {@code (turnNumber DESC, seqInTurn DESC)} so multiple
     * snapshots persisted within the same turn (one per relevant action,
     * RF-05) are deterministically resolved.
     */
    Optional<MatchSnapshotEntity> findTopByMatchIdOrderByTurnNumberDescSeqInTurnDesc(Long matchId);
}
