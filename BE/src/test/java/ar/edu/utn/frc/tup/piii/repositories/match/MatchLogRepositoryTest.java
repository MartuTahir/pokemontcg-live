package ar.edu.utn.frc.tup.piii.repositories.match;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ar.edu.utn.frc.tup.piii.entities.match.MatchEntity;
import ar.edu.utn.frc.tup.piii.entities.match.MatchLogEntity;
import ar.edu.utn.frc.tup.piii.entities.match.MatchStatus;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.dao.DataIntegrityViolationException;

@DataJpaTest
class MatchLogRepositoryTest {

    @Autowired
    private MatchLogRepository logRepository;

    @Autowired
    private TestEntityManager em;

    @Test
    void appendsEventsAndReturnsThemInSequenceOrder() {
        MatchEntity match = em.persist(MatchEntity.builder().status(MatchStatus.ACTIVE).build());

        logRepository.save(MatchLogEntity.builder()
                .match(match).seq(1L).turnNumber(1).eventType("DRAW").payload("{}").build());
        logRepository.save(MatchLogEntity.builder()
                .match(match).seq(3L).turnNumber(1).eventType("ATTACK").payload("{}").build());
        logRepository.save(MatchLogEntity.builder()
                .match(match).seq(2L).turnNumber(1).eventType("PLAY_BASIC").payload("{}").build());
        em.flush();

        List<MatchLogEntity> events = logRepository.findByMatchIdOrderBySeqAsc(match.getId());

        assertThat(events).extracting(MatchLogEntity::getEventType)
                .containsExactly("DRAW", "PLAY_BASIC", "ATTACK");
    }

    @Test
    void findsLastAppendedEventBySeq() {
        MatchEntity match = em.persist(MatchEntity.builder().status(MatchStatus.ACTIVE).build());

        logRepository.save(MatchLogEntity.builder()
                .match(match).seq(1L).turnNumber(1).eventType("DRAW").payload("{}").build());
        logRepository.save(MatchLogEntity.builder()
                .match(match).seq(2L).turnNumber(1).eventType("ATTACK").payload("{}").build());
        em.flush();

        assertThat(logRepository.findTopByMatchIdOrderBySeqDesc(match.getId()))
                .map(MatchLogEntity::getSeq)
                .contains(2L);
    }

    @Test
    void rejectsDuplicateSequenceWithinTheSameMatch() {
        MatchEntity match = em.persist(MatchEntity.builder().status(MatchStatus.ACTIVE).build());

        logRepository.save(MatchLogEntity.builder()
                .match(match).seq(1L).turnNumber(1).eventType("DRAW").payload("{}").build());
        em.flush();

        assertThatThrownBy(() -> {
            logRepository.save(MatchLogEntity.builder()
                    .match(match).seq(1L).turnNumber(1).eventType("DRAW").payload("{}").build());
            em.flush();
        }).isInstanceOf(DataIntegrityViolationException.class);
    }

    /**
     * The repository contract is append-only: no custom delete or update.
     * {@code JpaRepository} unfortunately exposes a delete by default — this
     * test guards against anyone adding a deleteBy/updateBy derived method.
     */
    @Test
    void repositoryContractIsAppendOnly() {
        List<String> declaredNames = Arrays.stream(MatchLogRepository.class.getDeclaredMethods())
                .map(Method::getName)
                .toList();

        assertThat(declaredNames)
                .noneMatch(n -> n.startsWith("delete") || n.startsWith("remove") || n.startsWith("update"));
    }
}
