package ar.edu.utn.frc.tup.piii.repositories.match;

import ar.edu.utn.frc.tup.piii.entities.match.MatchPlayerEntity;
import ar.edu.utn.frc.tup.piii.entities.match.MatchStatus;
import ar.edu.utn.frc.tup.piii.entities.match.PlayerSlot;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface MatchPlayerRepository extends JpaRepository<MatchPlayerEntity, Long> {

    List<MatchPlayerEntity> findByMatchId(Long matchId);

    boolean existsByDeck_Id(Long deckId);

    /**
     * Lobby listing for {@code GET /matches/open}: the creator row (one per
     * match) of every match in the given status. The {@link EntityGraph} fetches
     * {@code match}, {@code user} and {@code deck} in a single query so mapping
     * each row to {@code OpenMatchResponseDto} does not trigger N+1 lookups.
     */
    @EntityGraph(attributePaths = {"match", "user", "deck"})
    List<MatchPlayerEntity> findByMatch_StatusAndSlot(MatchStatus status, PlayerSlot slot);
}
