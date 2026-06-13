package ar.edu.utn.frc.tup.piii.repositories.match;

import static org.assertj.core.api.Assertions.assertThat;

import ar.edu.utn.frc.tup.piii.entities.match.MatchEntity;
import ar.edu.utn.frc.tup.piii.entities.match.MatchSnapshotEntity;
import ar.edu.utn.frc.tup.piii.entities.match.MatchStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;

@DataJpaTest
class MatchSnapshotRepositoryTest {

    @Autowired
    private MatchSnapshotRepository snapshotRepository;

    @Autowired
    private TestEntityManager em;

    @Test
    void persistsAndRetrievesLatestSnapshotByTurnNumber() {
        MatchEntity match = em.persist(MatchEntity.builder().status(MatchStatus.ACTIVE).build());

        snapshotRepository.save(MatchSnapshotEntity.builder()
                .match(match).turnNumber(1).seqInTurn(0).payload("{\"turn\":1}").build());
        snapshotRepository.save(MatchSnapshotEntity.builder()
                .match(match).turnNumber(3).seqInTurn(0).payload("{\"turn\":3}").build());
        snapshotRepository.save(MatchSnapshotEntity.builder()
                .match(match).turnNumber(2).seqInTurn(0).payload("{\"turn\":2}").build());
        em.flush();

        MatchSnapshotEntity latest = snapshotRepository
                .findTopByMatchIdOrderByTurnNumberDescSeqInTurnDesc(match.getId())
                .orElseThrow();

        assertThat(latest.getTurnNumber()).isEqualTo(3);
        assertThat(latest.getPayload()).isEqualTo("{\"turn\":3}");
        assertThat(latest.getCreatedAt()).isNotNull();
    }

    @Test
    void breaksTiesWithinTurnBySeqInTurn() {
        MatchEntity match = em.persist(MatchEntity.builder().status(MatchStatus.ACTIVE).build());

        snapshotRepository.save(MatchSnapshotEntity.builder()
                .match(match).turnNumber(5).seqInTurn(0).payload("draw").build());
        snapshotRepository.save(MatchSnapshotEntity.builder()
                .match(match).turnNumber(5).seqInTurn(2).payload("attack").build());
        snapshotRepository.save(MatchSnapshotEntity.builder()
                .match(match).turnNumber(5).seqInTurn(1).payload("play-basic").build());
        em.flush();

        MatchSnapshotEntity latest = snapshotRepository
                .findTopByMatchIdOrderByTurnNumberDescSeqInTurnDesc(match.getId())
                .orElseThrow();

        assertThat(latest.getTurnNumber()).isEqualTo(5);
        assertThat(latest.getSeqInTurn()).isEqualTo(2);
        assertThat(latest.getPayload()).isEqualTo("attack");
    }

    @Test
    void emptyWhenNoSnapshotForMatch() {
        MatchEntity match = em.persist(MatchEntity.builder().status(MatchStatus.WAITING).build());
        em.flush();

        assertThat(snapshotRepository.findTopByMatchIdOrderByTurnNumberDescSeqInTurnDesc(match.getId()))
                .isEmpty();
    }

    @Test
    void findsHighestSeqInTurnForGivenTurn() {
        MatchEntity match = em.persist(MatchEntity.builder().status(MatchStatus.ACTIVE).build());

        snapshotRepository.save(MatchSnapshotEntity.builder()
                .match(match).turnNumber(4).seqInTurn(0).payload("a").build());
        snapshotRepository.save(MatchSnapshotEntity.builder()
                .match(match).turnNumber(4).seqInTurn(1).payload("b").build());
        // A later turn must not leak into the turn-4 lookup.
        snapshotRepository.save(MatchSnapshotEntity.builder()
                .match(match).turnNumber(5).seqInTurn(0).payload("c").build());
        em.flush();

        assertThat(snapshotRepository
                .findTopByMatchIdAndTurnNumberOrderBySeqInTurnDesc(match.getId(), 4))
                .map(MatchSnapshotEntity::getSeqInTurn)
                .contains(1);
    }

    @Test
    void emptyHighestSeqInTurnWhenTurnHasNoSnapshot() {
        MatchEntity match = em.persist(MatchEntity.builder().status(MatchStatus.ACTIVE).build());
        em.flush();

        assertThat(snapshotRepository
                .findTopByMatchIdAndTurnNumberOrderBySeqInTurnDesc(match.getId(), 1))
                .isEmpty();
    }
}
