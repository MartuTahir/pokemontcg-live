package ar.edu.utn.frc.tup.piii.repositories.match;

import ar.edu.utn.frc.tup.piii.entities.match.MatchPlayerEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface MatchPlayerRepository extends JpaRepository<MatchPlayerEntity, Long> {

    List<MatchPlayerEntity> findByMatchId(Long matchId);
}
