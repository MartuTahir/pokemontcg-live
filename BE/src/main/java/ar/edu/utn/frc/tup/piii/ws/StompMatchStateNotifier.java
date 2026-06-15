package ar.edu.utn.frc.tup.piii.ws;

import ar.edu.utn.frc.tup.piii.dtos.matches.MatchStateDto;
import ar.edu.utn.frc.tup.piii.entities.match.MatchPlayerEntity;
import ar.edu.utn.frc.tup.piii.repositories.match.MatchPlayerRepository;
import ar.edu.utn.frc.tup.piii.services.MatchStateNotifier;
import ar.edu.utn.frc.tup.piii.services.MatchStatePerspectiveFilter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

/**
 * STOMP adapter for {@link MatchStateNotifier} (#218). Resolves the match's
 * players once and pushes each their perspective-filtered {@link MatchStateDto}
 * to {@code /user/queue/match/{id}/state} (Spring routes it to the session whose
 * {@code Principal.getName()} is the userId — same contract the action error
 * channel uses).
 *
 * <p>Best-effort by contract: the action has already been applied by the time
 * this runs, so a messaging/DB failure here is logged and swallowed rather than
 * surfaced to the player as a failed action.</p>
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class StompMatchStateNotifier implements MatchStateNotifier {

    static final String STATE_DESTINATION = "/queue/match/%d/state";

    private final SimpMessagingTemplate messagingTemplate;
    private final MatchStatePerspectiveFilter perspectiveFilter;
    private final MatchPlayerRepository matchPlayerRepository;

    @Override
    public void broadcastState(Long matchId) {
        String destination = String.format(STATE_DESTINATION, matchId);
        try {
            for (MatchPlayerEntity player : matchPlayerRepository.findByMatchId(matchId)) {
                if (player.getUser() == null) {
                    continue;
                }
                Long userId = player.getUser().getId();
                MatchStateDto state = perspectiveFilter.stateFor(matchId, userId);
                messagingTemplate.convertAndSendToUser(String.valueOf(userId), destination, state);
            }
        } catch (RuntimeException ex) {
            log.warn("Failed to broadcast state for match {}: {}", matchId, ex.getMessage());
        }
    }
}
