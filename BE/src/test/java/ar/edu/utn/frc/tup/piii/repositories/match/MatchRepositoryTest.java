package ar.edu.utn.frc.tup.piii.repositories.match;

import static org.assertj.core.api.Assertions.assertThat;

import ar.edu.utn.frc.tup.piii.entities.UserEntity;
import ar.edu.utn.frc.tup.piii.entities.match.MatchEndReason;
import ar.edu.utn.frc.tup.piii.entities.match.MatchEntity;
import ar.edu.utn.frc.tup.piii.entities.match.MatchStatus;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;

@DataJpaTest
class MatchRepositoryTest {

    @Autowired
    private MatchRepository matchRepository;

    @Autowired
    private TestEntityManager em;

    @Test
    void persistsMatchInWaitingStateWithTimestampsAndVersion() {
        MatchEntity saved = matchRepository.save(MatchEntity.builder()
                .status(MatchStatus.WAITING)
                .build());
        em.flush();
        em.clear();

        MatchEntity reloaded = matchRepository.findById(saved.getId()).orElseThrow();

        assertThat(reloaded.getStatus()).isEqualTo(MatchStatus.WAITING);
        assertThat(reloaded.getCreatedAt()).isNotNull();
        assertThat(reloaded.getVersion()).isNotNull();
        assertThat(reloaded.getWinner()).isNull();
        assertThat(reloaded.getSuddenDeathRounds()).isZero();
        assertThat(reloaded.getEndReason()).isNull();
        assertThat(reloaded.getStartedAt()).isNull();
        assertThat(reloaded.getFinishedAt()).isNull();
    }

    @Test
    void persistsEndReasonAndLifecycleTimestampsForFinishedMatches() {
        UserEntity winner = em.persist(UserEntity.builder()
                .username("ash")
                .passwordHash("hash")
                .build());
        LocalDateTime startedAt = LocalDateTime.now().minusMinutes(30);
        LocalDateTime finishedAt = LocalDateTime.now();

        MatchEntity saved = matchRepository.save(MatchEntity.builder()
                .status(MatchStatus.FINISHED)
                .winner(winner)
                .endReason(MatchEndReason.SURRENDER)
                .startedAt(startedAt)
                .finishedAt(finishedAt)
                .build());
        em.flush();
        em.clear();

        MatchEntity reloaded = matchRepository.findById(saved.getId()).orElseThrow();
        assertThat(reloaded.getEndReason()).isEqualTo(MatchEndReason.SURRENDER);
        assertThat(reloaded.getStartedAt()).isEqualToIgnoringNanos(startedAt);
        assertThat(reloaded.getFinishedAt()).isEqualToIgnoringNanos(finishedAt);
    }

    @Test
    void persistsSuddenDeathRoundCountForMatchesResolvedAfterTies() {
        UserEntity winner = em.persist(UserEntity.builder()
                .username("ash")
                .passwordHash("hash")
                .build());

        MatchEntity saved = matchRepository.save(MatchEntity.builder()
                .status(MatchStatus.FINISHED)
                .winner(winner)
                .suddenDeathRounds(2)
                .build());
        em.flush();
        em.clear();

        MatchEntity reloaded = matchRepository.findById(saved.getId()).orElseThrow();
        assertThat(reloaded.getSuddenDeathRounds()).isEqualTo(2);
    }

    @Test
    void linksWinnerWhenMatchFinishes() {
        UserEntity winner = em.persist(UserEntity.builder()
                .username("ash")
                .passwordHash("hash")
                .build());

        MatchEntity saved = matchRepository.save(MatchEntity.builder()
                .status(MatchStatus.FINISHED)
                .winner(winner)
                .build());
        em.flush();
        em.clear();

        MatchEntity reloaded = matchRepository.findById(saved.getId()).orElseThrow();
        assertThat(reloaded.getStatus()).isEqualTo(MatchStatus.FINISHED);
        assertThat(reloaded.getWinner().getUsername()).isEqualTo("ash");
    }

    @Test
    void findsMatchesByStatusForLobbyListing() {
        matchRepository.save(MatchEntity.builder().status(MatchStatus.WAITING).build());
        matchRepository.save(MatchEntity.builder().status(MatchStatus.WAITING).build());
        matchRepository.save(MatchEntity.builder().status(MatchStatus.ACTIVE).build());
        em.flush();

        List<MatchEntity> open = matchRepository.findByStatus(MatchStatus.WAITING);

        assertThat(open).hasSize(2);
    }
}
