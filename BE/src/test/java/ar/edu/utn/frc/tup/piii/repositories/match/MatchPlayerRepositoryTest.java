package ar.edu.utn.frc.tup.piii.repositories.match;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ar.edu.utn.frc.tup.piii.entities.DeckEntity;
import ar.edu.utn.frc.tup.piii.entities.UserEntity;
import ar.edu.utn.frc.tup.piii.entities.match.MatchEntity;
import ar.edu.utn.frc.tup.piii.entities.match.MatchPlayerEntity;
import ar.edu.utn.frc.tup.piii.entities.match.MatchStatus;
import ar.edu.utn.frc.tup.piii.entities.match.PlayerSlot;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.dao.DataIntegrityViolationException;

@DataJpaTest
class MatchPlayerRepositoryTest {

    @Autowired
    private MatchPlayerRepository matchPlayerRepository;

    @Autowired
    private TestEntityManager em;

    private MatchEntity match;
    private UserEntity ash;
    private UserEntity gary;
    private DeckEntity ashDeck;
    private DeckEntity garyDeck;

    @BeforeEach
    void setUp() {
        ash = em.persist(UserEntity.builder().username("ash").passwordHash("h").build());
        gary = em.persist(UserEntity.builder().username("gary").passwordHash("h").build());
        ashDeck = em.persist(DeckEntity.builder().user(ash).name("Ash deck").build());
        garyDeck = em.persist(DeckEntity.builder().user(gary).name("Gary deck").build());
        match = em.persist(MatchEntity.builder().status(MatchStatus.SETUP).build());
    }

    @Test
    void persistsBothPlayersOfAMatch() {
        matchPlayerRepository.save(MatchPlayerEntity.builder()
                .match(match).user(ash).deck(ashDeck).slot(PlayerSlot.ONE).build());
        matchPlayerRepository.save(MatchPlayerEntity.builder()
                .match(match).user(gary).deck(garyDeck).slot(PlayerSlot.TWO).build());
        em.flush();

        List<MatchPlayerEntity> players = matchPlayerRepository.findByMatchId(match.getId());

        assertThat(players).hasSize(2);
        assertThat(players).extracting(MatchPlayerEntity::getSlot)
                .containsExactlyInAnyOrder(PlayerSlot.ONE, PlayerSlot.TWO);
    }

    @Test
    void rejectsTwoPlayersInTheSameSlot() {
        matchPlayerRepository.save(MatchPlayerEntity.builder()
                .match(match).user(ash).deck(ashDeck).slot(PlayerSlot.ONE).build());
        em.flush();

        assertThatThrownBy(() -> {
            matchPlayerRepository.save(MatchPlayerEntity.builder()
                    .match(match).user(gary).deck(garyDeck).slot(PlayerSlot.ONE).build());
            em.flush();
        }).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void rejectsSameUserInBothSlots() {
        matchPlayerRepository.save(MatchPlayerEntity.builder()
                .match(match).user(ash).deck(ashDeck).slot(PlayerSlot.ONE).build());
        em.flush();

        assertThatThrownBy(() -> {
            matchPlayerRepository.save(MatchPlayerEntity.builder()
                    .match(match).user(ash).deck(ashDeck).slot(PlayerSlot.TWO).build());
            em.flush();
        }).isInstanceOf(DataIntegrityViolationException.class);
    }
}
