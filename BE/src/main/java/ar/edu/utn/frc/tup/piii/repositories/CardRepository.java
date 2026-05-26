package ar.edu.utn.frc.tup.piii.repositories;

import ar.edu.utn.frc.tup.piii.entities.CardEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * Spring Data repository for {@link CardEntity}. The identifier is the
 * pokemontcg.io card id (a {@code String}, e.g. {@code "xy1-1"}).
 */
@Repository
public interface CardRepository extends JpaRepository<CardEntity, String> {

    List<CardEntity> findBySetCode(String setCode);

    long countBySetCode(String setCode);
}
