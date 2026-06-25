package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.dtos.matches.MatchStateDto;
import ar.edu.utn.frc.tup.piii.services.MatchStatePerspectiveFilter;
import ar.edu.utn.frc.tup.piii.services.MatchStateService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * #218 pass-through {@link MatchStatePerspectiveFilter}: delegates to
 * {@link MatchStateService#getMatchState(Long, Long)}, which already returns a
 * perspective-filtered view (#126 — the opponent's hand is exposed only as a
 * count). #219 keeps this delegation and adds the data-leak guard
 * ({@code MatchStatePerspectiveWhitelistTest}); the filtering itself lives in
 * {@code MatchStateDtoMapper} plus the perspective-safe DTO shapes.
 */
@Component
@RequiredArgsConstructor
public class DefaultMatchStatePerspectiveFilter implements MatchStatePerspectiveFilter {

    private final MatchStateService matchStateService;

    @Override
    public MatchStateDto stateFor(Long matchId, Long viewerUserId) {
        return matchStateService.getMatchState(matchId, viewerUserId);
    }
}
