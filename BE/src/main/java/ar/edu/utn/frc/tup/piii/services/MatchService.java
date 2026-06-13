package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.dtos.matches.MatchCreatedResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.matches.OpenMatchResponseDto;
import ar.edu.utn.frc.tup.piii.entities.UserEntity;
import java.util.List;

/**
 * Match creation and lobby listing (Fase 4, #124). The transition to
 * {@code SETUP}/{@code ACTIVE} and the in-game flow belong to other components.
 */
public interface MatchService {

    /**
     * Creates a match in {@code WAITING}, registering {@code creator} as
     * {@code Player.ONE} with the given deck.
     *
     * @param deckId  the deck the creator brings; must belong to them and be a
     *                valid RF-04 deck
     * @param creator the authenticated user creating the match
     * @return the id of the created match
     * @throws ar.edu.utn.frc.tup.piii.services.exceptions.DeckNotFoundException
     *         if the deck does not exist or is not owned by the creator (404)
     * @throws ar.edu.utn.frc.tup.piii.services.exceptions.DeckInvalidException
     *         if the deck breaks an RF-04 construction rule (422)
     */
    MatchCreatedResponseDto createMatch(Long deckId, UserEntity creator);

    /**
     * Lists the matches waiting for a second player, excluding those created by
     * the requesting user (you cannot join your own match).
     *
     * @param currentUserId the requesting user's id
     * @return the open matches, possibly empty
     */
    List<OpenMatchResponseDto> listOpenMatches(Long currentUserId);
}
