package ar.edu.utn.frc.tup.piii.services.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.edu.utn.frc.tup.piii.dtos.matches.LogEntryDto;
import ar.edu.utn.frc.tup.piii.dtos.matches.MatchStateDto;
import ar.edu.utn.frc.tup.piii.dtos.matches.SurrenderResponseDto;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.entities.UserEntity;
import ar.edu.utn.frc.tup.piii.entities.match.MatchEndReason;
import ar.edu.utn.frc.tup.piii.entities.match.MatchEntity;
import ar.edu.utn.frc.tup.piii.entities.match.MatchLogEntity;
import ar.edu.utn.frc.tup.piii.entities.match.MatchPlayerEntity;
import ar.edu.utn.frc.tup.piii.entities.match.MatchSnapshotEntity;
import ar.edu.utn.frc.tup.piii.entities.match.MatchStatus;
import ar.edu.utn.frc.tup.piii.entities.match.PlayerSlot;
import ar.edu.utn.frc.tup.piii.mappers.MatchStateDtoMapper;
import ar.edu.utn.frc.tup.piii.match.MatchStateRegistry;
import ar.edu.utn.frc.tup.piii.match.snapshot.GameStateCodec;
import ar.edu.utn.frc.tup.piii.repositories.match.MatchLogRepository;
import ar.edu.utn.frc.tup.piii.repositories.match.MatchPlayerRepository;
import ar.edu.utn.frc.tup.piii.repositories.match.MatchRepository;
import ar.edu.utn.frc.tup.piii.repositories.match.MatchSnapshotRepository;
import ar.edu.utn.frc.tup.piii.services.exceptions.MatchNotFoundException;
import ar.edu.utn.frc.tup.piii.services.exceptions.MatchNotInProgressException;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class MatchStateServiceImplTest {

    private static final Long MATCH_ID = 10L;

    @Mock private MatchRepository matchRepository;
    @Mock private MatchPlayerRepository matchPlayerRepository;
    @Mock private MatchSnapshotRepository snapshotRepository;
    @Mock private MatchLogRepository logRepository;
    @Mock private GameStateCodec codec;
    @Mock private MatchStateRegistry registry;
    @Mock private MatchStateDtoMapper stateMapper;

    @InjectMocks private MatchStateServiceImpl service;

    private UserEntity userOne;
    private UserEntity userTwo;
    private MatchPlayerEntity playerOne;
    private MatchPlayerEntity playerTwo;
    private MatchEntity match;

    @BeforeEach
    void fixtures() {
        userOne = UserEntity.builder().id(1L).username("ash").build();
        userTwo = UserEntity.builder().id(2L).username("gary").build();
        playerOne = MatchPlayerEntity.builder().user(userOne).slot(PlayerSlot.ONE).build();
        playerTwo = MatchPlayerEntity.builder().user(userTwo).slot(PlayerSlot.TWO).build();
        match = MatchEntity.builder().id(MATCH_ID).status(MatchStatus.ACTIVE).build();
    }

    private void matchExists() {
        when(matchRepository.findById(MATCH_ID)).thenReturn(Optional.of(match));
    }

    @Nested
    class PersistSnapshot {

        @Test
        void firstActionOfTurnPersistsSeqZeroAndCaches() {
            matchExists();
            GameState state = GameState.builder().turnNumber(2).build();
            when(snapshotRepository.findTopByMatchIdAndTurnNumberOrderBySeqInTurnDesc(MATCH_ID, 2))
                    .thenReturn(Optional.empty());
            when(codec.serialize(state)).thenReturn("json");

            service.persistSnapshot(MATCH_ID, state);

            ArgumentCaptor<MatchSnapshotEntity> saved = ArgumentCaptor.forClass(MatchSnapshotEntity.class);
            verify(snapshotRepository).save(saved.capture());
            assertThat(saved.getValue().getSeqInTurn()).isZero();
            assertThat(saved.getValue().getTurnNumber()).isEqualTo(2);
            assertThat(saved.getValue().getPayload()).isEqualTo("json");
            assertThat(saved.getValue().getMatch()).isSameAs(match);
            verify(registry).put(MATCH_ID, state);
        }

        @Test
        void subsequentActionInSameTurnIncrementsSeqInTurn() {
            matchExists();
            GameState state = GameState.builder().turnNumber(5).build();
            when(snapshotRepository.findTopByMatchIdAndTurnNumberOrderBySeqInTurnDesc(MATCH_ID, 5))
                    .thenReturn(Optional.of(MatchSnapshotEntity.builder().seqInTurn(2).build()));
            when(codec.serialize(state)).thenReturn("json");

            service.persistSnapshot(MATCH_ID, state);

            ArgumentCaptor<MatchSnapshotEntity> saved = ArgumentCaptor.forClass(MatchSnapshotEntity.class);
            verify(snapshotRepository).save(saved.capture());
            assertThat(saved.getValue().getSeqInTurn()).isEqualTo(3);
        }

        @Test
        void unknownMatchThrowsNotFound() {
            when(matchRepository.findById(MATCH_ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.persistSnapshot(MATCH_ID, GameState.builder().build()))
                    .isInstanceOf(MatchNotFoundException.class);
        }
    }

    @Nested
    class Reconstruct {

        @Test
        void rehydratesLatestSnapshotAndCaches() {
            matchExists();
            GameState rebuilt = GameState.builder().turnNumber(9).build();
            when(snapshotRepository.findTopByMatchIdOrderByTurnNumberDescSeqInTurnDesc(MATCH_ID))
                    .thenReturn(Optional.of(MatchSnapshotEntity.builder().payload("json").build()));
            when(codec.deserialize("json")).thenReturn(rebuilt);

            GameState result = service.reconstruct(MATCH_ID);

            assertThat(result).isSameAs(rebuilt);
            verify(registry).put(MATCH_ID, rebuilt);
        }

        @Test
        void noSnapshotThrowsNotFound() {
            matchExists();
            when(snapshotRepository.findTopByMatchIdOrderByTurnNumberDescSeqInTurnDesc(MATCH_ID))
                    .thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.reconstruct(MATCH_ID))
                    .isInstanceOf(MatchNotFoundException.class);
        }
    }

    @Nested
    class GetMatchState {

        @Test
        void resolvesRequesterPerspectiveAndDelegatesToMapper() {
            matchExists();
            GameState state = GameState.builder().build();
            MatchStateDto expected = MatchStateDto.builder().matchId(MATCH_ID).build();
            when(matchPlayerRepository.findByMatchId(MATCH_ID)).thenReturn(List.of(playerOne, playerTwo));
            when(registry.find(MATCH_ID)).thenReturn(Optional.of(state));
            when(logRepository.findByMatchIdOrderBySeqAsc(MATCH_ID)).thenReturn(List.of());
            when(stateMapper.toMatchStateDto(
                    eq(MATCH_ID), eq(MatchStatus.ACTIVE), eq(state), eq(Player.ONE),
                    eq("ash"), eq("gary"), isNull(), isNull(), anyList()))
                    .thenReturn(expected);

            assertThat(service.getMatchState(MATCH_ID, 1L)).isSameAs(expected);
        }

        @Test
        void reconstructsFromSnapshotWhenNotInMemory() {
            matchExists();
            GameState rebuilt = GameState.builder().build();
            when(matchPlayerRepository.findByMatchId(MATCH_ID)).thenReturn(List.of(playerOne, playerTwo));
            when(registry.find(MATCH_ID)).thenReturn(Optional.empty());
            when(snapshotRepository.findTopByMatchIdOrderByTurnNumberDescSeqInTurnDesc(MATCH_ID))
                    .thenReturn(Optional.of(MatchSnapshotEntity.builder().payload("json").build()));
            when(codec.deserialize("json")).thenReturn(rebuilt);
            when(logRepository.findByMatchIdOrderBySeqAsc(MATCH_ID)).thenReturn(List.of());
            when(stateMapper.toMatchStateDto(any(), any(), eq(rebuilt), any(), any(), any(), any(), any(), anyList()))
                    .thenReturn(MatchStateDto.builder().build());

            service.getMatchState(MATCH_ID, 2L);

            verify(registry).put(MATCH_ID, rebuilt);
        }

        @Test
        void finishedMatchResolvesWinnerSlotAndEndReason() {
            match.setStatus(MatchStatus.FINISHED);
            match.setWinner(userTwo);
            match.setEndReason(MatchEndReason.PRIZES);
            matchExists();
            when(matchPlayerRepository.findByMatchId(MATCH_ID)).thenReturn(List.of(playerOne, playerTwo));
            when(registry.find(MATCH_ID)).thenReturn(Optional.of(GameState.builder().build()));
            when(logRepository.findByMatchIdOrderBySeqAsc(MATCH_ID)).thenReturn(List.of());
            when(stateMapper.toMatchStateDto(any(), any(), any(), any(), any(), any(), any(), any(), anyList()))
                    .thenReturn(MatchStateDto.builder().build());

            service.getMatchState(MATCH_ID, 1L);

            ArgumentCaptor<Object> winner = ArgumentCaptor.forClass(Object.class);
            ArgumentCaptor<String> endReason = ArgumentCaptor.forClass(String.class);
            verify(stateMapper).toMatchStateDto(
                    eq(MATCH_ID), eq(MatchStatus.FINISHED), any(), eq(Player.ONE),
                    any(), any(), winner.capture(), endReason.capture(), anyList());
            assertThat(winner.getValue()).isEqualTo(2);
            assertThat(endReason.getValue()).isEqualTo("PRIZES");
        }

        @Test
        void nonParticipantThrowsNotFound() {
            matchExists();
            when(matchPlayerRepository.findByMatchId(MATCH_ID)).thenReturn(List.of(playerOne, playerTwo));

            assertThatThrownBy(() -> service.getMatchState(MATCH_ID, 99L))
                    .isInstanceOf(MatchNotFoundException.class);
        }
    }

    @Nested
    class GetLog {

        @Test
        void filtersEntriesBelowFromTurn() {
            matchExists();
            when(matchPlayerRepository.findByMatchId(MATCH_ID)).thenReturn(List.of(playerOne, playerTwo));
            MatchLogEntity turnOne = MatchLogEntity.builder().id(1L).seq(1L).turnNumber(1).build();
            MatchLogEntity turnThree = MatchLogEntity.builder().id(2L).seq(2L).turnNumber(3).build();
            when(logRepository.findByMatchIdOrderBySeqAsc(MATCH_ID))
                    .thenReturn(List.of(turnOne, turnThree));
            when(stateMapper.toLogEntryDto(turnThree))
                    .thenReturn(LogEntryDto.builder().seq(2L).turnNumber(3).build());

            List<LogEntryDto> log = service.getLog(MATCH_ID, 1L, 3);

            assertThat(log).extracting(LogEntryDto::getTurnNumber).containsExactly(3);
            verify(stateMapper, never()).toLogEntryDto(turnOne);
        }

        @Test
        void nonParticipantThrowsNotFound() {
            matchExists();
            when(matchPlayerRepository.findByMatchId(MATCH_ID)).thenReturn(List.of(playerOne, playerTwo));

            assertThatThrownBy(() -> service.getLog(MATCH_ID, 99L, null))
                    .isInstanceOf(MatchNotFoundException.class);
        }
    }

    @Nested
    class AppendLog {

        @Test
        void computesNextMonotonicSeq() {
            matchExists();
            when(logRepository.findTopByMatchIdOrderBySeqDesc(MATCH_ID))
                    .thenReturn(Optional.of(MatchLogEntity.builder().seq(5L).build()));

            long seq = service.appendLog(MATCH_ID, 3, "DRAW", "{}");

            assertThat(seq).isEqualTo(6L);
            ArgumentCaptor<MatchLogEntity> saved = ArgumentCaptor.forClass(MatchLogEntity.class);
            verify(logRepository).save(saved.capture());
            assertThat(saved.getValue().getSeq()).isEqualTo(6L);
            assertThat(saved.getValue().getTurnNumber()).isEqualTo(3);
            assertThat(saved.getValue().getEventType()).isEqualTo("DRAW");
        }

        @Test
        void firstEventStartsAtSeqOne() {
            matchExists();
            when(logRepository.findTopByMatchIdOrderBySeqDesc(MATCH_ID)).thenReturn(Optional.empty());

            assertThat(service.appendLog(MATCH_ID, 1, "TURN_STARTED", "{}")).isEqualTo(1L);
        }
    }

    @Nested
    class Surrender {

        @Test
        void marksFinishedWithOpponentAsWinnerAndLogs() {
            matchExists();
            when(matchPlayerRepository.findByMatchId(MATCH_ID)).thenReturn(List.of(playerOne, playerTwo));
            when(snapshotRepository.findTopByMatchIdOrderByTurnNumberDescSeqInTurnDesc(MATCH_ID))
                    .thenReturn(Optional.of(MatchSnapshotEntity.builder().turnNumber(4).build()));
            when(logRepository.findTopByMatchIdOrderBySeqDesc(MATCH_ID)).thenReturn(Optional.empty());

            SurrenderResponseDto response = service.surrender(MATCH_ID, 1L);

            assertThat(match.getStatus()).isEqualTo(MatchStatus.FINISHED);
            assertThat(match.getWinner()).isSameAs(userTwo);
            assertThat(match.getEndReason()).isEqualTo(MatchEndReason.SURRENDER);
            assertThat(match.getFinishedAt()).isNotNull();
            verify(matchRepository).save(match);

            ArgumentCaptor<MatchLogEntity> log = ArgumentCaptor.forClass(MatchLogEntity.class);
            verify(logRepository).save(log.capture());
            assertThat(log.getValue().getEventType()).isEqualTo("SURRENDER");
            assertThat(log.getValue().getTurnNumber()).isEqualTo(4);

            assertThat(response.getState()).isEqualTo("FINISHED");
            assertThat(response.getWinner()).isEqualTo(2);
            assertThat(response.getEndReason()).isEqualTo("SURRENDER");
        }

        @Test
        void alreadyFinishedThrowsConflict() {
            match.setStatus(MatchStatus.FINISHED);
            matchExists();

            assertThatThrownBy(() -> service.surrender(MATCH_ID, 1L))
                    .isInstanceOf(MatchNotInProgressException.class);
        }

        @Test
        void nonParticipantThrowsNotFound() {
            matchExists();
            when(matchPlayerRepository.findByMatchId(MATCH_ID)).thenReturn(List.of(playerOne, playerTwo));

            assertThatThrownBy(() -> service.surrender(MATCH_ID, 99L))
                    .isInstanceOf(MatchNotFoundException.class);
        }

        @Test
        void withoutOpponentThrowsConflict() {
            matchExists();
            when(matchPlayerRepository.findByMatchId(MATCH_ID)).thenReturn(List.of(playerOne));

            assertThatThrownBy(() -> service.surrender(MATCH_ID, 1L))
                    .isInstanceOf(MatchNotInProgressException.class);
        }
    }
}
