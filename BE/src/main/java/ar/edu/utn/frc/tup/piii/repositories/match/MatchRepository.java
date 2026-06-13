package ar.edu.utn.frc.tup.piii.repositories.match;

import ar.edu.utn.frc.tup.piii.entities.match.MatchEntity;
import ar.edu.utn.frc.tup.piii.entities.match.MatchStatus;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface MatchRepository extends JpaRepository<MatchEntity, Long> {

    /** Lobby listing — used by {@code GET /matches/open} to return WAITING matches. */
    List<MatchEntity> findByStatus(MatchStatus status);
}
