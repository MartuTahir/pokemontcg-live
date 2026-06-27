package ar.edu.utn.frc.tup.piii.ws;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import ar.edu.utn.frc.tup.piii.dtos.matches.LogEntryDto;
import ar.edu.utn.frc.tup.piii.dtos.matches.MatchStateDto;
import ar.edu.utn.frc.tup.piii.services.MatchStatePerspectiveFilter;
import ar.edu.utn.frc.tup.piii.services.exceptions.MatchNotFoundException;
import java.security.Principal;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.Message;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.web.socket.messaging.SessionSubscribeEvent;

/**
 * #222 — the resubscribe listener resends the perspective-filtered state only
 * when a participant subscribes to its own state channel, and stays silent
 * otherwise (wrong destination, missing principal, non-participant).
 */
@ExtendWith(MockitoExtension.class)
class MatchStateResubscribeListenerTest {

    private static final long USER_ID = 42L;
    private static final long MATCH_ID = 7L;
    private static final String STATE_DESTINATION = "/user/queue/match/7/state";
    private static final String SENT_DESTINATION = "/queue/match/7/state";

    @Mock private SimpMessagingTemplate messagingTemplate;
    @Mock private MatchStatePerspectiveFilter perspectiveFilter;
    @InjectMocks private MatchStateResubscribeListener listener;

    @Test
    @DisplayName("Participante se resuscribe al canal de estado → reenvía su DTO filtrado solo a él")
    void participantResubscribes_resendsFilteredStateToThatUserOnly() {
        MatchStateDto state = MatchStateDto.builder().matchId(MATCH_ID).state("ACTIVE").build();
        when(perspectiveFilter.stateFor(MATCH_ID, USER_ID)).thenReturn(state);

        listener.onSubscribe(subscribeEvent(STATE_DESTINATION, principal(String.valueOf(USER_ID))));

        verify(messagingTemplate)
                .convertAndSendToUser(String.valueOf(USER_ID), SENT_DESTINATION, state);
    }

    @Test
    @DisplayName("El reenvío de reconexión incluye el log completo (#387 lo consume el registro)")
    void resend_keepsFullLog() {
        List<LogEntryDto> log = List.of(
                LogEntryDto.builder().seq(1L).eventType("COIN_FLIP_QUESTION").build(),
                LogEntryDto.builder().seq(2L).eventType("TURN_STARTED").build());
        MatchStateDto state = MatchStateDto.builder()
                .matchId(MATCH_ID)
                .state("ACTIVE")
                .log(log)
                .build();
        when(perspectiveFilter.stateFor(MATCH_ID, USER_ID)).thenReturn(state);

        listener.onSubscribe(subscribeEvent(STATE_DESTINATION, principal(String.valueOf(USER_ID))));

        ArgumentCaptor<MatchStateDto> sent = ArgumentCaptor.forClass(MatchStateDto.class);
        verify(messagingTemplate)
                .convertAndSendToUser(eq(String.valueOf(USER_ID)), eq(SENT_DESTINATION), sent.capture());
        assertThat(sent.getValue().getLog())
                .as("la reconexión debe reenviar el log completo para el registro #387")
                .isEqualTo(log);
    }

    @Test
    @DisplayName("Suscripción a otro destino → no reenvía nada")
    void subscribeToUnrelatedDestination_doesNothing() {
        listener.onSubscribe(subscribeEvent("/user/queue/errors", principal(String.valueOf(USER_ID))));

        verifyNoInteractions(perspectiveFilter, messagingTemplate);
    }

    @Test
    @DisplayName("No participante (filtro tira 404) → no reenvía estado (RNF-03)")
    void nonParticipant_doesNotReceiveState() {
        when(perspectiveFilter.stateFor(MATCH_ID, USER_ID))
                .thenThrow(new MatchNotFoundException("no disponible"));

        listener.onSubscribe(subscribeEvent(STATE_DESTINATION, principal(String.valueOf(USER_ID))));

        verify(messagingTemplate, never()).convertAndSendToUser(any(), any(String.class), any());
    }

    @Test
    @DisplayName("Sin Principal en la suscripción → no reenvía nada")
    void missingPrincipal_doesNothing() {
        listener.onSubscribe(subscribeEvent(STATE_DESTINATION, null));

        verifyNoInteractions(perspectiveFilter, messagingTemplate);
    }

    @Test
    @DisplayName("Principal no numérico → no reenvía nada")
    void nonNumericPrincipal_doesNothing() {
        listener.onSubscribe(subscribeEvent(STATE_DESTINATION, principal("not-a-number")));

        verifyNoInteractions(perspectiveFilter, messagingTemplate);
    }

    private SessionSubscribeEvent subscribeEvent(String destination, Principal user) {
        StompHeaderAccessor accessor = StompHeaderAccessor.create(StompCommand.SUBSCRIBE);
        accessor.setDestination(destination);
        Message<byte[]> message = MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());
        return new SessionSubscribeEvent(this, message, user);
    }

    private Principal principal(String name) {
        return () -> name;
    }
}
