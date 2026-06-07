package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.dtos.decks.DeckDetailResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.decks.DeckRequestDto;
import ar.edu.utn.frc.tup.piii.dtos.decks.DeckResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.decks.DeckValidationResponseDto;
import ar.edu.utn.frc.tup.piii.entities.UserEntity;
import java.util.List;

/**
 * CRUD of decks scoped to the current user (RF-04, RF-05 ownership).
 *
 * <p>Every read and every mutation is filtered by the owner's id: the service
 * never returns or operates on a deck that does not belong to the caller.
 * Ownership leaks are avoided by raising {@code DeckNotFoundException}
 * uniformly when either the deck does not exist OR it exists but is not
 * owned by the caller (same 404 response).</p>
 */
public interface DeckService {

    /** Lists the decks owned by the user, as a summary projection. */
    List<DeckResponseDto> listDecks(Long userId);

    /** Returns a deck in detail (with its full composition). */
    DeckDetailResponseDto getDeck(Long deckId, Long userId);

    /** Creates a new deck owned by {@code owner}. Validates RF-04 before persisting. */
    DeckDetailResponseDto createDeck(DeckRequestDto request, UserEntity owner);

    /** Fully replaces the name and composition of an existing deck. Re-validates RF-04. */
    DeckDetailResponseDto updateDeck(Long deckId, DeckRequestDto request, Long userId);

    /** Removes a deck owned by the user. */
    void deleteDeck(Long deckId, Long userId);

    /**
     * Dry-run revalidation of a persisted deck against RF-04. Never mutates the
     * deck and never throws {@code DeckInvalidException}: always returns the
     * outcome (valid + list of violations). Raises {@code DeckNotFoundException}
     * when the deck does not exist or is not owned by the caller.
     */
    DeckValidationResponseDto validateExistingDeck(Long deckId, Long userId);
}
