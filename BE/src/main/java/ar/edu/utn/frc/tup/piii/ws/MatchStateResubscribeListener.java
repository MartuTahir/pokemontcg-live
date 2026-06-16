package ar.edu.utn.frc.tup.piii.ws;

import ar.edu.utn.frc.tup.piii.dtos.matches.MatchStateDto;
import ar.edu.utn.frc.tup.piii.services.MatchStatePerspectiveFilter;
import ar.edu.utn.frc.tup.piii.services.exceptions.MatchNotFoundException;
import java.security.Principal;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.messaging.SessionSubscribeEvent;

/**
 * Reconnection resend (#222 / RNF-05). When a client (re)subscribes to its
 * per-user state channel {@code /user/queue/match/{id}/state}, this listener
 * pushes that single subscriber the latest perspective-filtered
 * {@link MatchStateDto} — reconstructed from the last persisted snapshot when
 * the registry is cold (e.g. after a server restart). A player that drops and
 * comes back recovers the board without losing their turn.
 *
 * <p>The resend is <strong>per-subscriber</strong>, never a broadcast: the
 * already-connected opponent is untouched (that is {@link StompMatchStateNotifier}'s
 * job after an action). Participation is enforced by reusing the same
 * perspective read the REST endpoint uses — a non-participant resolves to a
 * {@link MatchNotFoundException} and gets nothing (RNF-03).</p>
 *
 * <p>The full event log is intentionally dropped from the resend ({@code log}
 * is left {@code null}): it can be heavy and the client pulls history on demand
 * from its own REST endpoint ({@code GET /matches/{id}/log}, #126). The resend
 * is the board, not the history.</p>
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class MatchStateResubscribeListener {

    /**
     * The client-facing user destination of the state channel.
     * {@code convertAndSendToUser} prepends {@code /user} to
     * {@link StompMatchStateNotifier#STATE_DESTINATION}, so a re-subscribing
     * client targets {@code /user/queue/match/{id}/state}; we match that exact
     * shape and capture the match id.
     */
    private static final Pattern STATE_SUBSCRIPTION = Pattern.compile(
            "^/user" + StompMatchStateNotifier.STATE_DESTINATION.replace("%d", "(\\d+)") + "$");

    private final SimpMessagingTemplate messagingTemplate;
    private final MatchStatePerspectiveFilter perspectiveFilter;

    @EventListener
    public void onSubscribe(SessionSubscribeEvent event) {
        String destination = StompHeaderAccessor.wrap(event.getMessage()).getDestination();
        if (destination == null) {
            return;
        }
        Matcher matcher = STATE_SUBSCRIPTION.matcher(destination);
        if (!matcher.matches()) {
            return;
        }
        Long userId = resolveUserId(event.getUser());
        if (userId == null) {
            return;
        }
        resendState(Long.parseLong(matcher.group(1)), userId);
    }

    private void resendState(Long matchId, Long userId) {
        try {
            MatchStateDto state = perspectiveFilter.stateFor(matchId, userId);
            // The reconnect resend carries the board, not the history: the full
            // log can be heavy, so we drop it and let the client pull it on demand
            // from GET /matches/{id}/log (#126). null signals "not included" (vs an
            // empty list, which would read as "no events").
            state.setLog(null);
            messagingTemplate.convertAndSendToUser(
                    String.valueOf(userId),
                    String.format(StompMatchStateNotifier.STATE_DESTINATION, matchId),
                    state);
        } catch (MatchNotFoundException ex) {
            // RNF-03: a non-participant (or a match that vanished) gets nothing —
            // the same 404 the REST read raises, swallowed so the SUBSCRIBE frame
            // still completes for the client.
            log.debug("No state resent on resubscribe (match {}, user {}): {}",
                    matchId, userId, ex.getMessage());
        } catch (RuntimeException ex) {
            // Best-effort: a messaging/DB failure here must not break the client's
            // subscription. The client can always fall back to the REST read.
            log.warn("Failed to resend state on resubscribe (match {}, user {}): {}",
                    matchId, userId, ex.getMessage());
        }
    }

    private Long resolveUserId(Principal principal) {
        if (principal == null || principal.getName() == null) {
            return null;
        }
        try {
            return Long.valueOf(principal.getName());
        } catch (NumberFormatException ex) {
            return null;
        }
    }
}
