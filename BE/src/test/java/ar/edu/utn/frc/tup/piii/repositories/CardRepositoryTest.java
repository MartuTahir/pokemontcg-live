package ar.edu.utn.frc.tup.piii.repositories;

import static org.assertj.core.api.Assertions.assertThat;

import ar.edu.utn.frc.tup.piii.engine.model.card.CardType;
import ar.edu.utn.frc.tup.piii.engine.model.card.ElementType;
import ar.edu.utn.frc.tup.piii.entities.CardEntity;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

@DataJpaTest
class CardRepositoryTest {

    @Autowired
    private CardRepository cardRepository;

    private CardEntity sampleVenusaur() {
        return CardEntity.builder()
                .id("xy1-1")
                .name("Venusaur-EX")
                .type(CardType.POKEMON_EX)
                .elementType(ElementType.GRASS)
                .hp(180)
                .weaknessType(ElementType.FIRE)
                .retreatCost(4)
                .imageUrl("https://images.pokemontcg.io/xy1/1.png")
                .setCode("xy1")
                .cardNumber("1")
                .build();
    }

    @Test
    void savesAndRetrievesCardByItsApiId() {
        cardRepository.save(sampleVenusaur());

        Optional<CardEntity> found = cardRepository.findById("xy1-1");

        assertThat(found).isPresent();
        assertThat(found.get().getName()).isEqualTo("Venusaur-EX");
        assertThat(found.get().getType()).isEqualTo(CardType.POKEMON_EX);
        assertThat(found.get().getHp()).isEqualTo(180);
    }

    @Test
    void findsAndCountsCardsBySetCode() {
        cardRepository.save(sampleVenusaur());
        cardRepository.save(CardEntity.builder()
                .id("base1-1")
                .name("Alakazam")
                .type(CardType.POKEMON_FASE_2)
                .setCode("base1")
                .build());

        List<CardEntity> xy1Cards = cardRepository.findBySetCode("xy1");

        assertThat(xy1Cards).hasSize(1);
        assertThat(xy1Cards.get(0).getId()).isEqualTo("xy1-1");
        assertThat(cardRepository.countBySetCode("xy1")).isEqualTo(1);
        assertThat(cardRepository.countBySetCode("base1")).isEqualTo(1);
    }

    @Test
    void allowsNullableFieldsForNonPokemonCards() {
        CardEntity energy = CardEntity.builder()
                .id("xy1-140")
                .name("Grass Energy")
                .type(CardType.ENERGIA_BASICA)
                .setCode("xy1")
                .build();

        cardRepository.save(energy);

        CardEntity found = cardRepository.findById("xy1-140").orElseThrow();
        assertThat(found.getHp()).isNull();
        assertThat(found.getRetreatCost()).isNull();
    }
}
