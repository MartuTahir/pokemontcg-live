package ar.edu.utn.frc.tup.piii.repositories;

import ar.edu.utn.frc.tup.piii.entities.CardEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

/**
 * Spring Data repository for {@link CardEntity}. The identifier is the
 * pokemontcg.io card id (a {@code String}, e.g. {@code "xy1-1"}).
 *
 * <p>Extends {@link JpaSpecificationExecutor} so the service layer can build
 * dynamic WHERE clauses from optional filters (set, type, ...).</p>
 */
@Repository
public interface CardRepository
        extends JpaRepository<CardEntity, String>, JpaSpecificationExecutor<CardEntity> {

    List<CardEntity> findBySetCode(String setCode);

    long countBySetCode(String setCode);
}
