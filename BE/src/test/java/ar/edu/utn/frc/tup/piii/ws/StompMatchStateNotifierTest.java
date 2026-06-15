package ar.edu.utn.frc.tup.piii.ws;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.edu.utn.frc.tup.piii.dtos.matches.MatchStateDto;
import ar.edu.utn.frc.tup.piii.entities.UserEntity;
import ar.edu.utn.frc.tup.piii.entities.match.MatchPlayerEntity;
import ar.edu.utn.frc.tup.piii.repositories.match.MatchPlayerRepository;
import ar.edu.utn.frc.tup.piii.services.MatchStatePerspectiveFilter;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.simp.SimpMessagingTemplate;

@ExtendWith(MockitoExtension.class)
class StompMatchStateNotifierTest {

    private static final long MATCH_ID = 42L;
    private static final long P1_ID = 10L;
    private static final long P2_ID = 20L;

    @Mock private SimpMessagingTemplate messagingTemplate;
    @Mock private MatchStatePerspectiveFilter perspectiveFilter;
    @Mock private MatchPlayerRepository matchPlayerRepository;

    @InjectMocks private StompMatchStateNotifier notifier;

    @Test
    @DisplayName("empuja a CADA jugador su propio estado filtrado, leyendo los players una sola vez")
    void broadcastState_pushesEachPlayerOwnState() {
        MatchStateDto p1State = mock(MatchStateDto.class);
        MatchStateDto p2State = mock(MatchStateDto.class);
        List<MatchPlayerEntity> players = List.of(player(P1_ID), player(P2_ID));
        when(matchPlayerRepository.findByMatchId(MATCH_ID)).thenReturn(players);
        when(perspectiveFilter.stateFor(MATCH_ID, P1_ID)).thenReturn(p1State);
        when(perspectiveFilter.stateFor(MATCH_ID, P2_ID)).thenReturn(p2State);

        notifier.broadcastState(MATCH_ID);

        verify(matchPlayerRepository, times(1)).findByMatchId(MATCH_ID);
        verify(messagingTemplate).convertAndSendToUser("10", "/queue/match/42/state", p1State);
        verify(messagingTemplate).convertAndSendToUser("20", "/queue/match/42/state", p2State);
    }

    @Test
    @DisplayName("si el filtro/transporte falla: no propaga (la acción ya fue aplicada)")
    void broadcastState_failure_isSwallowed() {
        List<MatchPlayerEntity> players = List.of(player(P1_ID));
        when(matchPlayerRepository.findByMatchId(MATCH_ID)).thenReturn(players);
        when(perspectiveFilter.stateFor(MATCH_ID, P1_ID)).thenThrow(new IllegalStateException("boom"));

        assertThatCode(() -> notifier.broadcastState(MATCH_ID)).doesNotThrowAnyException();
    }

    private static MatchPlayerEntity player(long userId) {
        UserEntity user = mock(UserEntity.class);
        when(user.getId()).thenReturn(userId);
        MatchPlayerEntity player = mock(MatchPlayerEntity.class);
        when(player.getUser()).thenReturn(user);
        return player;
    }
}
