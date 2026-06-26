package ar.edu.utn.frc.tup.piii.repositories;

import static org.assertj.core.api.Assertions.assertThat;

import ar.edu.utn.frc.tup.piii.engine.model.card.CardType;
import ar.edu.utn.frc.tup.piii.entities.CardEntity;
import ar.edu.utn.frc.tup.piii.entities.DeckCardEntity;
import ar.edu.utn.frc.tup.piii.entities.DeckCardId;
import ar.edu.utn.frc.tup.piii.entities.DeckEntity;
import ar.edu.utn.frc.tup.piii.entities.UserEntity;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;

@DataJpaTest
class DeckRepositoryTest {

    @Autowired
    private DeckRepository deckRepository;

    @Autowired
    private TestEntityManager em;

    private DeckEntity persistDeckWithOneCard() {
        UserEntity user = em.persist(UserEntity.builder()
                .username("ash")
                .passwordHash("hash")
                .build());
        CardEntity card = em.persist(CardEntity.builder()
                .id("xy1-1")
                .name("Venusaur-EX")
                .type(CardType.POKEMON_EX)
                .setCode("xy1")
                .build());

        DeckEntity deck = DeckEntity.builder()
                .user(user)
                .name("Grass Starter")
                .build();

        DeckCardEntity line = DeckCardEntity.builder()
                .id(new DeckCardId())
                .card(card)
                .quantity(4)
                .build();
        deck.addCard(line);

        return deckRepository.save(deck);
    }

    @Test
    void persistsDeckAndCascadesItsCardLines() {
        DeckEntity saved = persistDeckWithOneCard();
        em.flush();
        em.clear();

        DeckEntity reloaded = deckRepository.findById(saved.getId()).orElseThrow();

        assertThat(reloaded.getName()).isEqualTo("Grass Starter");
        assertThat(reloaded.getCreatedAt()).isNotNull();
        assertThat(reloaded.getUpdatedAt()).isNotNull();
        assertThat(reloaded.getUser().getUsername()).isEqualTo("ash");
        assertThat(reloaded.getCards()).hasSize(1);

        DeckCardEntity line = reloaded.getCards().get(0);
        assertThat(line.getQuantity()).isEqualTo(4);
        assertThat(line.getCard().getId()).isEqualTo("xy1-1");
        assertThat(line.getId().getDeckId()).isEqualTo(saved.getId());
        assertThat(line.getId().getCardId()).isEqualTo("xy1-1");
    }

    @Test
    void findsDecksByOwner() {
        DeckEntity saved = persistDeckWithOneCard();
        em.flush();

        List<DeckEntity> decks = deckRepository.findByUserIdAndDeletedFalse(saved.getUser().getId());

        assertThat(decks).hasSize(1);
        assertThat(decks.get(0).getId()).isEqualTo(saved.getId());
    }
}
