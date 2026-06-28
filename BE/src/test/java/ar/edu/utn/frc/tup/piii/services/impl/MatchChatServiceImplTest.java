package ar.edu.utn.frc.tup.piii.services.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import ar.edu.utn.frc.tup.piii.dtos.matches.MatchStateDto;
import ar.edu.utn.frc.tup.piii.dtos.matches.ws.ErrorCode;
import ar.edu.utn.frc.tup.piii.dtos.matches.ws.MatchChatMessageRequest;
import ar.edu.utn.frc.tup.piii.entities.match.MatchEntity;
import ar.edu.utn.frc.tup.piii.entities.match.MatchStatus;
import ar.edu.utn.frc.tup.piii.repositories.match.MatchRepository;
import ar.edu.utn.frc.tup.piii.services.MatchChatService.MatchChatResult;
import ar.edu.utn.frc.tup.piii.services.MatchStateService;
import ar.edu.utn.frc.tup.piii.services.exceptions.MatchNotInProgressException;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class MatchChatServiceImplTest {

    private static final long MATCH_ID = 7L;
    private static final long USER_ID = 42L;

    @Mock private MatchRepository matchRepository;
    @Mock private MatchStateService matchStateService;

    private MatchChatServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new MatchChatServiceImpl(matchRepository, matchStateService);
    }

    @Test
    void send_acceptsMessageAndStoresHistory() {
        MatchEntity match = mock(MatchEntity.class);
        when(match.getStatus()).thenReturn(MatchStatus.ACTIVE);
        when(matchRepository.findById(MATCH_ID)).thenReturn(Optional.of(match));
        when(matchStateService.getMatchState(MATCH_ID, USER_ID)).thenReturn(MatchStateDto.builder()
                .yourUsername("Ash")
                .opponentUsername("Gary")
                .build());

        MatchChatResult result = service.send(MATCH_ID, USER_ID, new MatchChatMessageRequest("  Hola  "));

        assertThat(result).isInstanceOf(MatchChatResult.Accepted.class);
        MatchChatResult.Accepted accepted = (MatchChatResult.Accepted) result;
        assertThat(accepted.message().seq()).isEqualTo(1L);
        assertThat(accepted.message().text()).isEqualTo("Hola");
        assertThat(accepted.message().senderUsername()).isEqualTo("Ash");
        assertThat(service.getHistory(MATCH_ID, USER_ID)).hasSize(1);
    }

    @Test
    void send_rejectsBlankMessage() {
        MatchEntity match = mock(MatchEntity.class);
        when(match.getStatus()).thenReturn(MatchStatus.ACTIVE);
        when(matchRepository.findById(MATCH_ID)).thenReturn(Optional.of(match));
        when(matchStateService.getMatchState(MATCH_ID, USER_ID)).thenReturn(MatchStateDto.builder()
                .yourUsername("Ash")
                .build());

        MatchChatResult result = service.send(MATCH_ID, USER_ID, new MatchChatMessageRequest("   "));

        assertThat(result).isInstanceOf(MatchChatResult.Rejected.class);
        assertThat(((MatchChatResult.Rejected) result).errorCode()).isEqualTo(ErrorCode.CHAT_EMPTY_MESSAGE);
    }

    @Test
    void send_rejectsTooLongMessage() {
        MatchEntity match = mock(MatchEntity.class);
        when(match.getStatus()).thenReturn(MatchStatus.ACTIVE);
        when(matchRepository.findById(MATCH_ID)).thenReturn(Optional.of(match));
        when(matchStateService.getMatchState(MATCH_ID, USER_ID)).thenReturn(MatchStateDto.builder()
                .yourUsername("Ash")
                .build());

        String text = "a".repeat(281);
        MatchChatResult result = service.send(MATCH_ID, USER_ID, new MatchChatMessageRequest(text));

        assertThat(result).isInstanceOf(MatchChatResult.Rejected.class);
        assertThat(((MatchChatResult.Rejected) result).errorCode()).isEqualTo(ErrorCode.CHAT_MESSAGE_TOO_LONG);
    }

    @Test
    void getHistory_requiresAnActiveMatch() {
        MatchEntity match = mock(MatchEntity.class);
        when(match.getStatus()).thenReturn(MatchStatus.FINISHED);
        when(matchRepository.findById(MATCH_ID)).thenReturn(Optional.of(match));

        org.assertj.core.api.Assertions.assertThatThrownBy(() -> service.getHistory(MATCH_ID, USER_ID))
                .isInstanceOf(MatchNotInProgressException.class);
    }
}
