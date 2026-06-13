package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.dtos.matches.JoinMatchResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.matches.MatchCreatedResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.matches.OpenMatchResponseDto;
import ar.edu.utn.frc.tup.piii.entities.UserEntity;
import java.util.List;

/**
 * Match creation, lobby listing (Fase 4, #124) and the second player joining
 * (#125). The in-game flow (from {@code ACTIVE} onwards) belongs to other
 * components.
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

    /**
     * Joins {@code joiner} to a {@code WAITING} match as {@code Player.TWO} with
     * the given deck and transitions the match {@code WAITING -> SETUP}. The
     * transition relies on the match's optimistic version, so two players racing
     * to take the empty slot fail-fast instead of both joining.
     *
     * @param matchId the match to join
     * @param deckId  the deck the joiner brings; must belong to them and be a
     *                valid RF-04 deck
     * @param joiner  the authenticated user joining the match
     * @return the id of the joined match (now in {@code SETUP})
     * @throws ar.edu.utn.frc.tup.piii.services.exceptions.MatchNotFoundException
     *         if no match exists with that id (404)
     * @throws ar.edu.utn.frc.tup.piii.services.exceptions.MatchFullException
     *         if the match is not in {@code WAITING} anymore (409)
     * @throws ar.edu.utn.frc.tup.piii.services.exceptions.CannotJoinOwnMatchException
     *         if the joiner is the match creator (409)
     * @throws ar.edu.utn.frc.tup.piii.services.exceptions.DeckNotFoundException
     *         if the deck does not exist or is not owned by the joiner (404)
     * @throws ar.edu.utn.frc.tup.piii.services.exceptions.DeckInvalidException
     *         if the deck breaks an RF-04 construction rule (422)
     */
    JoinMatchResponseDto joinMatch(Long matchId, Long deckId, UserEntity joiner);
}
