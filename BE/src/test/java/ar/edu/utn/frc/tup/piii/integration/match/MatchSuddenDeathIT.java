package ar.edu.utn.frc.tup.piii.integration.match;

import static org.assertj.core.api.Assertions.assertThat;

import ar.edu.utn.frc.tup.piii.entities.UserEntity;
import ar.edu.utn.frc.tup.piii.entities.match.MatchEndReason;
import ar.edu.utn.frc.tup.piii.entities.match.MatchEntity;
import ar.edu.utn.frc.tup.piii.entities.match.MatchSnapshotEntity;
import ar.edu.utn.frc.tup.piii.entities.match.MatchStatus;
import ar.edu.utn.frc.tup.piii.integration.AbstractIntegrationTest;
import ar.edu.utn.frc.tup.piii.repositories.match.MatchRepository;
import ar.edu.utn.frc.tup.piii.repositories.match.MatchSnapshotRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

/**
 * Fase 4 QA (#129) — sudden-death contract on persistence.
 *
 * <p>{@code MatchEntity.suddenDeathRounds} is a counter (not a boolean) per
 * Juan's design note on #123: it records how many 1-prize replays the engine
 * needed to break the tie of game-rules.md §RF-01f ("último Premio y último
 * Pokémon noqueado en el mismo ataque"). The round number and initial-prize
 * count live inside the serialized {@code MatchState} payload of the latest
 * snapshot — they are NOT separate rows. These tests pin the four invariants
 * that surface from that decision:</p>
 *
 * <ul>
 *   <li>A regular match closes with {@code suddenDeathRounds = 0} (default).</li>
 *   <li>Setting the counter to >= 1 round-trips through JPA.</li>
 *   <li>The snapshot payload reflects the current sudden-death round.</li>
 *   <li>After a cache clear (restart simulation) the match is reconstructed
 *       inside the correct sudden-death round, both at the counter level and
 *       in the snapshot payload.</li>
 * </ul>
 *
 * <p>What is intentionally NOT tested here is "the engine reached sudden death
 * from a real game" — that lives in the engine's unit tests (Fase 2). What we
 * test is that the persistence layer carries the contract safely once the
 * engine writes it.</p>
 */
class MatchSuddenDeathIT extends AbstractIntegrationTest {

    @Autowired private MatchITSupport support;
    @Autowired private MatchRepository matchRepository;
    @Autowired private MatchSnapshotRepository snapshotRepository;
    @PersistenceContext private EntityManager entityManager;

    @BeforeEach
    void cleanState() {
        support.resetAll();
    }

    @Test
    @Transactional
    @DisplayName("Partida normal cierra con suddenDeathRounds = 0 (default de la columna)")
    void normalMatch_closesWithZeroSuddenDeathRounds() {
        UserEntity winner = support.registerUser("sd-normal");
        MatchEntity match = matchRepository.save(MatchEntity.builder()
                .status(MatchStatus.ACTIVE)
                .suddenDeathRounds(0)
                .build());

        MatchEntity active = matchRepository.findById(match.getId()).orElseThrow();
        active.setStatus(MatchStatus.FINISHED);
        active.setEndReason(MatchEndReason.PRIZES);
        active.setWinner(winner);
        active.setFinishedAt(LocalDateTime.now());
        matchRepository.save(active);

        entityManager.flush();
        entityManager.clear();

        MatchEntity reloaded = matchRepository.findById(match.getId()).orElseThrow();
        assertThat(reloaded.getSuddenDeathRounds())
                .as("Una partida resuelta sin empate no debe contar rondas de muerte súbita")
                .isZero();
    }

    @Test
    @Transactional
    @DisplayName("Doble victoria → suddenDeathRounds >= 1 round-trip por JPA")
    void doubleVictory_persistsSuddenDeathCounterAtLeastOne() {
        UserEntity winner = support.registerUser("sd-double");
        MatchEntity match = matchRepository.save(MatchEntity.builder()
                .status(MatchStatus.ACTIVE)
                .suddenDeathRounds(0)
                .build());

        MatchEntity active = matchRepository.findById(match.getId()).orElseThrow();
        // Engine resuelve la doble victoria con un round de muerte súbita.
        active.setSuddenDeathRounds(1);
        active.setStatus(MatchStatus.FINISHED);
        active.setEndReason(MatchEndReason.PRIZES);
        active.setWinner(winner);
        active.setFinishedAt(LocalDateTime.now());
        matchRepository.save(active);

        entityManager.flush();
        entityManager.clear();

        MatchEntity reloaded = matchRepository.findById(match.getId()).orElseThrow();
        assertThat(reloaded.getSuddenDeathRounds())
                .as("Una doble victoria debe quedar con al menos 1 round de muerte súbita")
                .isGreaterThanOrEqualTo(1);
    }

    @Test
    @Transactional
    @DisplayName("El snapshot guarda el round actual de muerte súbita en su payload")
    void snapshot_carriesCurrentSuddenDeathRound() {
        MatchEntity match = matchRepository.save(MatchEntity.builder()
                .status(MatchStatus.ACTIVE)
                .suddenDeathRounds(0)
                .build());

        // El engine persistiría el round dentro del MatchState serializado.
        // Modelamos eso embebiendo suddenDeathRound en el payload JSON.
        String suddenDeathPayload = "{\"turn\":3,\"phase\":\"ATTACK\",\"suddenDeathRound\":2}";
        snapshotRepository.save(MatchSnapshotEntity.builder()
                .match(match)
                .turnNumber(3)
                .seqInTurn(0)
                .payload(suddenDeathPayload)
                .build());

        entityManager.flush();
        entityManager.clear();

        Optional<MatchSnapshotEntity> latest =
                snapshotRepository.findTopByMatchIdOrderByTurnNumberDescSeqInTurnDesc(match.getId());
        assertThat(latest).isPresent();
        assertThat(latest.get().getPayload())
                .as("El round de muerte súbita debe viajar dentro del payload")
                .contains("\"suddenDeathRound\":2");
    }

    @Test
    @Transactional
    @DisplayName("MatchEndReason.SUDDEN_DEATH persiste y se recupera correctamente")
    void suddenDeathEndReason_persistsAndReloads() {
        UserEntity winner = support.registerUser("sd-reason");
        MatchEntity match = matchRepository.save(MatchEntity.builder()
                .status(MatchStatus.ACTIVE)
                .suddenDeathRounds(1)
                .build());

        MatchEntity active = matchRepository.findById(match.getId()).orElseThrow();
        active.setStatus(MatchStatus.FINISHED);
        active.setEndReason(MatchEndReason.SUDDEN_DEATH);
        active.setWinner(winner);
        active.setFinishedAt(LocalDateTime.now());
        matchRepository.save(active);

        entityManager.flush();
        entityManager.clear();

        MatchEntity reloaded = matchRepository.findById(match.getId()).orElseThrow();
        assertThat(reloaded.getEndReason())
                .as("El end_reason SUDDEN_DEATH debe sobrevivir el round-trip JPA")
                .isEqualTo(MatchEndReason.SUDDEN_DEATH);
    }

    @Test
    @Transactional
    @DisplayName("Restart simulation: la partida se reconstruye dentro del round de muerte súbita correcto")
    void restart_reconstructsMatchInsideCorrectSuddenDeathRound() {
        MatchEntity match = matchRepository.save(MatchEntity.builder()
                .status(MatchStatus.ACTIVE)
                .suddenDeathRounds(2)
                .build());

        snapshotRepository.save(MatchSnapshotEntity.builder()
                .match(match)
                .turnNumber(5)
                .seqInTurn(0)
                .payload("{\"turn\":5,\"suddenDeathRound\":2}")
                .build());

        // Restart-equivalent: drop in-memory state, only Testcontainer survives.
        entityManager.flush();
        entityManager.clear();

        MatchEntity reloadedMatch = matchRepository.findById(match.getId()).orElseThrow();
        MatchSnapshotEntity reloadedSnap = snapshotRepository
                .findTopByMatchIdOrderByTurnNumberDescSeqInTurnDesc(match.getId()).orElseThrow();

        assertThat(reloadedMatch.getSuddenDeathRounds())
                .as("Counter persistido sobrevive el restart")
                .isEqualTo(2);
        assertThat(reloadedSnap.getPayload())
                .as("Snapshot reconstruido refleja el round correcto")
                .contains("\"suddenDeathRound\":2");
    }
}
