package ar.edu.utn.frc.tup.piii.services.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.edu.utn.frc.tup.piii.dtos.matches.MatchStateDto;
import ar.edu.utn.frc.tup.piii.services.MatchStateService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DefaultMatchStatePerspectiveFilterTest {

    @Mock private MatchStateService matchStateService;

    @InjectMocks private DefaultMatchStatePerspectiveFilter filter;

    @Test
    @DisplayName("delega en MatchStateService.getMatchState (que ya filtra por perspectiva, #126)")
    void delegatesToMatchStateService() {
        MatchStateDto dto = mock(MatchStateDto.class);
        when(matchStateService.getMatchState(5L, 9L)).thenReturn(dto);

        assertThat(filter.stateFor(5L, 9L)).isSameAs(dto);
        verify(matchStateService).getMatchState(5L, 9L);
    }
}
