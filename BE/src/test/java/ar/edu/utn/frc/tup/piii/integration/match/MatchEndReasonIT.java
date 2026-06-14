package ar.edu.utn.frc.tup.piii.integration.match;

import static org.assertj.core.api.Assertions.assertThat;

import ar.edu.utn.frc.tup.piii.entities.UserEntity;
import ar.edu.utn.frc.tup.piii.entities.match.MatchEndReason;
import ar.edu.utn.frc.tup.piii.entities.match.MatchEntity;
import ar.edu.utn.frc.tup.piii.entities.match.MatchStatus;
import ar.edu.utn.frc.tup.piii.integration.AbstractIntegrationTest;
import ar.edu.utn.frc.tup.piii.repositories.match.MatchRepository;
import java.time.LocalDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * Fase 4 QA (#129) — every {@link MatchEndReason} value the model declares must
 * round-trip through JPA: writing the column persists it, reading it back
 * returns it intact. The companion E2E covers {@code SURRENDER} end-to-end; the
 * three engine-driven outcomes ({@code PRIZES}, {@code KNOCKOUT},
 * {@code DECK_OUT}) are not yet wired through any user-facing endpoint — only
 * the engine itself produces them — so we force the state directly on the
 * entity and assert the persistence layer carries them safely.
 *
 * <p>What is intentionally NOT tested here is "the engine reached this end
 * reason from a real game" — that is the {@code VictoryConditionChecker}'s
 * responsibility in Fase 2 and is already covered by its unit tests.</p>
 */
class MatchEndReasonIT extends AbstractIntegrationTest {

    @Autowired private MatchITSupport support;
    @Autowired private MatchRepository matchRepository;

    @BeforeEach
    void cleanState() {
        support.resetAll();
    }

    @Test
    @DisplayName("PRIZES — la columna persiste y se relee igual")
    void prizes_persistsAndReloads() {
        assertEndReasonRoundTrips(MatchEndReason.PRIZES, "trainer-prizes");
    }

    @Test
    @DisplayName("KNOCKOUT — la columna persiste y se relee igual")
    void knockout_persistsAndReloads() {
        assertEndReasonRoundTrips(MatchEndReason.KNOCKOUT, "trainer-knockout");
    }

    @Test
    @DisplayName("DECK_OUT — la columna persiste y se relee igual")
    void deckOut_persistsAndReloads() {
        assertEndReasonRoundTrips(MatchEndReason.DECK_OUT, "trainer-deckout");
    }

    private void assertEndReasonRoundTrips(MatchEndReason reason, String username) {
        UserEntity winner = support.registerUser(username);
        MatchEntity match = MatchEntity.builder()
                .status(MatchStatus.ACTIVE)
                .suddenDeathRounds(0)
                .build();
        Long matchId = matchRepository.save(match).getId();

        // Engine-equivalent close: at most this code in the engine drives FINISHED.
        MatchEntity active = matchRepository.findById(matchId).orElseThrow();
        active.setStatus(MatchStatus.FINISHED);
        active.setEndReason(reason);
        active.setWinner(winner);
        active.setFinishedAt(LocalDateTime.now());
        matchRepository.save(active);

        MatchEntity reloaded = matchRepository.findById(matchId).orElseThrow();
        assertThat(reloaded.getStatus()).isEqualTo(MatchStatus.FINISHED);
        assertThat(reloaded.getEndReason()).isEqualTo(reason);
        assertThat(reloaded.getWinner().getId()).isEqualTo(winner.getId());
        assertThat(reloaded.getFinishedAt()).isNotNull();
    }
}
