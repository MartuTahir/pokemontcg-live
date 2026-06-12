package ar.edu.utn.frc.tup.piii.repositories;

import static org.assertj.core.api.Assertions.assertThat;

import ar.edu.utn.frc.tup.piii.entities.CardEntity;
import ar.edu.utn.frc.tup.piii.engine.model.card.CardType;
import ar.edu.utn.frc.tup.piii.services.specs.CardSpecifications;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

/**
 * Verifies that {@link CardSpecifications} predicates actually translate to
 * filtering WHERE clauses against the DB (H2 in the test slice).
 */
@DataJpaTest
class CardRepositorySpecificationTest {

    @Autowired
    private CardRepository cardRepository;

    @BeforeEach
    void seed() {
        cardRepository.saveAll(List.of(
                CardEntity.builder().id("xy1-1").name("Venusaur-EX")
                        .type(CardType.POKEMON_EX).setCode("xy1").build(),
                CardEntity.builder().id("xy1-2").name("Bulbasaur")
                        .type(CardType.POKEMON_BASICO).setCode("xy1").build(),
                CardEntity.builder().id("base1-1").name("Alakazam")
                        .type(CardType.POKEMON_FASE_2).setCode("base1").build()
        ));
    }

    @Test
    void filterBySetReturnsOnlyMatches() {
        var spec = Specification.where(CardSpecifications.hasSetCode("xy1"));

        var page = cardRepository.findAll(spec, PageRequest.of(0, 10, Sort.by("id")));

        assertThat(page.getTotalElements()).isEqualTo(2);
        assertThat(page.getContent()).extracting(CardEntity::getId)
                .containsExactly("xy1-1", "xy1-2");
    }

    @Test
    void filterByTypeReturnsOnlyMatches() {
        var spec = Specification.where(CardSpecifications.hasType(CardType.POKEMON_EX));

        var matches = cardRepository.findAll(spec, PageRequest.of(0, 10));

        assertThat(matches.getContent()).hasSize(1);
        assertThat(matches.getContent().get(0).getId()).isEqualTo("xy1-1");
    }

    @Test
    void combinedFiltersAreIntersected() {
        var spec = Specification
                .where(CardSpecifications.hasSetCode("xy1"))
                .and(CardSpecifications.hasType(CardType.POKEMON_BASICO));

        var matches = cardRepository.findAll(spec, PageRequest.of(0, 10));

        assertThat(matches.getContent()).hasSize(1);
        assertThat(matches.getContent().get(0).getId()).isEqualTo("xy1-2");
    }

    @Test
    void nullSpecsAreIgnoredAndReturnEverything() {
        var spec = Specification
                .where(CardSpecifications.hasSetCode(null))
                .and(CardSpecifications.hasType(null));

        var all = cardRepository.findAll(spec, PageRequest.of(0, 10));

        assertThat(all.getTotalElements()).isEqualTo(3);
    }
}
