package ar.edu.utn.frc.tup.piii.repositories;

import ar.edu.utn.frc.tup.piii.entities.DeckEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * Spring Data repository for {@link DeckEntity}.
 */
@Repository
public interface DeckRepository extends JpaRepository<DeckEntity, Long> {

    List<DeckEntity> findByUserId(Long userId);
}
