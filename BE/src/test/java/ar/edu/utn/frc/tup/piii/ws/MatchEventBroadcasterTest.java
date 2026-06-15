package ar.edu.utn.frc.tup.piii.ws;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import ar.edu.utn.frc.tup.piii.dtos.matches.ws.MatchEventMessage;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEvent;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEventType;
import ar.edu.utn.frc.tup.piii.engine.event.PrizeTakenEvent;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.mappers.MatchEventMessageMapper;
import ar.edu.utn.frc.tup.piii.match.MatchContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.simp.SimpMessagingTemplate;

@ExtendWith(MockitoExtension.class)
class MatchEventBroadcasterTest {

    private static final long MATCH_ID = 42L;

    @Mock private MatchEventPublisher publisher;
    @Mock private SimpMessagingTemplate messagingTemplate;
    @Mock private MatchEventMessageMapper eventMapper;

    @InjectMocks private MatchEventBroadcaster broadcaster;

    @AfterEach
    void clearContext() {
        MatchContext.clear();
    }

    @Test
    @DisplayName("register() se suscribe como listener del publisher del engine")
    void register_subscribesToPublisher() {
        broadcaster.register();

        verify(publisher).register(broadcaster);
    }

    @Test
    @DisplayName("con match bindeado: narra el evento público al topic (no toca estado)")
    void withBoundMatch_narratesPublicEvent() {
        MatchEvent event = new PrizeTakenEvent(Player.ONE, 3);
        MatchEventMessage message = MatchEventMessage.builder()
                .type(MatchEventType.PRIZE_TAKEN.name()).player("ONE").prizesRemaining(3).build();
        when(eventMapper.toMessage(event)).thenReturn(message);

        MatchContext.set(MATCH_ID);
        broadcaster.onMatchEvent(event);

        verify(messagingTemplate).convertAndSend("/topic/match/42/events", message);
    }

    @Test
    @DisplayName("sin match bindeado: skip total (no narra ni mapea)")
    void withoutBoundMatch_skips() {
        broadcaster.onMatchEvent(new PrizeTakenEvent(Player.ONE, 3));

        verifyNoInteractions(messagingTemplate, eventMapper);
    }

    @Test
    @DisplayName("si la narración falla: no propaga (no rompe la cadena del Observer)")
    void narrationFailure_isSwallowed() {
        MatchEvent event = new PrizeTakenEvent(Player.ONE, 3);
        when(eventMapper.toMessage(event)).thenThrow(new IllegalStateException("boom"));

        MatchContext.set(MATCH_ID);

        assertThatCode(() -> broadcaster.onMatchEvent(event)).doesNotThrowAnyException();
    }
}
