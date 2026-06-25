package ar.edu.utn.frc.tup.piii.integration.match;

import static org.assertj.core.api.Assertions.assertThat;

import ar.edu.utn.frc.tup.piii.entities.match.MatchEntity;
import ar.edu.utn.frc.tup.piii.entities.match.MatchLogEntity;
import ar.edu.utn.frc.tup.piii.entities.match.MatchSnapshotEntity;
import ar.edu.utn.frc.tup.piii.entities.match.MatchStatus;
import ar.edu.utn.frc.tup.piii.integration.AbstractIntegrationTest;
import ar.edu.utn.frc.tup.piii.repositories.match.MatchLogRepository;
import ar.edu.utn.frc.tup.piii.repositories.match.MatchRepository;
import ar.edu.utn.frc.tup.piii.repositories.match.MatchSnapshotRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

/**
 * Fase 4 QA (#129) — persistence contract of {@code MatchSnapshotEntity} and
 * {@code MatchLogEntity}:
 *
 * <ul>
 *   <li><b>Server restart simulation</b>: a snapshot persisted in one
 *       persistence context must reload identical when every in-memory cache
 *       is dropped. We flush + clear the Hibernate session and re-query — the
 *       singleton Testcontainer survives, the cache does not, which is what a
 *       fresh JVM would see on reboot.</li>
 *   <li><b>Append-only log</b>: writing a new entry never overwrites a previous
 *       one; the ordered read returns every entry ever inserted.</li>
 *   <li><b>{@code seq_in_turn} tie-breaker</b>: when multiple snapshots share
 *       the same {@code turn_number}, the reconstruction read must pick the
 *       one with the highest {@code seq_in_turn} (RF-05).</li>
 * </ul>
 */
class MatchPersistenceIT extends AbstractIntegrationTest {

    @Autowired private MatchITSupport support;
    @Autowired private MatchRepository matchRepository;
    @Autowired private MatchSnapshotRepository snapshotRepository;
    @Autowired private MatchLogRepository logRepository;
    @PersistenceContext private EntityManager entityManager;

    @BeforeEach
    void cleanState() {
        support.resetAll();
    }

    @Test
    @Transactional
    @DisplayName("Snapshot reconstruye intacto después de limpiar la sesión (restart simulation)")
    void snapshot_reloadsAfterCacheClear() {
        MatchEntity match = matchRepository.save(MatchEntity.builder()
                .status(MatchStatus.ACTIVE)
                .suddenDeathRounds(0)
                .build());
        Long matchId = match.getId();
        String payload = "{\"turn\":1,\"phase\":\"MAIN\"}";

        snapshotRepository.save(MatchSnapshotEntity.builder()
                .match(match)
                .turnNumber(1)
                .seqInTurn(0)
                .payload(payload)
                .build());

        // Force everything to disk and drop in-memory state — what a real
        // process restart leaves the next JVM looking at.
        entityManager.flush();
        entityManager.clear();

        Optional<MatchSnapshotEntity> latest =
                snapshotRepository.findTopByMatchIdOrderByTurnNumberDescSeqInTurnDesc(matchId);
        assertThat(latest).isPresent();
        assertThat(latest.get().getTurnNumber()).isEqualTo(1);
        assertThat(latest.get().getSeqInTurn()).isZero();
        assertThat(latest.get().getPayload()).isEqualTo(payload);
        assertThat(latest.get().getMatch().getId()).isEqualTo(matchId);
    }

    @Test
    @Transactional
    @DisplayName("Match log es append-only: cada entry queda y se lee en orden")
    void log_isAppendOnly_andReadInOrder() {
        MatchEntity match = matchRepository.save(MatchEntity.builder()
                .status(MatchStatus.ACTIVE)
                .suddenDeathRounds(0)
                .build());

        for (long i = 1; i <= 5; i++) {
            logRepository.save(MatchLogEntity.builder()
                    .match(match)
                    .seq(i)
                    .turnNumber((int) i)
                    .eventType("ACTION_" + i)
                    .payload("{\"i\":" + i + "}")
                    .build());
        }

        entityManager.flush();
        entityManager.clear();

        List<MatchLogEntity> entries = logRepository.findByMatchIdOrderBySeqAsc(match.getId());
        assertThat(entries).hasSize(5);
        for (int i = 0; i < entries.size(); i++) {
            assertThat(entries.get(i).getSeq()).isEqualTo(i + 1L);
            assertThat(entries.get(i).getEventType()).isEqualTo("ACTION_" + (i + 1));
        }
    }

    @Test
    @Transactional
    @DisplayName("seq_in_turn tie-breaker: la reconstrucción agarra el snapshot de mayor seqInTurn")
    void snapshot_pickHighestSeqInTurn_inSameTurn() {
        MatchEntity match = matchRepository.save(MatchEntity.builder()
                .status(MatchStatus.ACTIVE)
                .suddenDeathRounds(0)
                .build());

        // Tres snapshots del MISMO turn_number con distintos seq_in_turn.
        // Insertamos desordenados a propósito para probar el ORDER BY.
        snapshotRepository.save(MatchSnapshotEntity.builder()
                .match(match).turnNumber(7).seqInTurn(1).payload("{\"v\":1}").build());
        snapshotRepository.save(MatchSnapshotEntity.builder()
                .match(match).turnNumber(7).seqInTurn(2).payload("{\"v\":2}").build());
        snapshotRepository.save(MatchSnapshotEntity.builder()
                .match(match).turnNumber(7).seqInTurn(0).payload("{\"v\":0}").build());

        entityManager.flush();
        entityManager.clear();

        Optional<MatchSnapshotEntity> latest =
                snapshotRepository.findTopByMatchIdOrderByTurnNumberDescSeqInTurnDesc(match.getId());
        assertThat(latest).isPresent();
        assertThat(latest.get().getTurnNumber()).isEqualTo(7);
        assertThat(latest.get().getSeqInTurn())
                .as("Reconstrucción debe agarrar el snapshot con mayor seq_in_turn")
                .isEqualTo(2);
        assertThat(latest.get().getPayload()).isEqualTo("{\"v\":2}");
    }
}
