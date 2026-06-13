package ar.edu.utn.frc.tup.piii.controllers;

import ar.edu.utn.frc.tup.piii.auth.CurrentUserProvider;
import ar.edu.utn.frc.tup.piii.dtos.common.ErrorApi;
import ar.edu.utn.frc.tup.piii.dtos.decks.DeckDetailResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.decks.DeckInvalidResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.decks.DeckRequestDto;
import ar.edu.utn.frc.tup.piii.dtos.decks.DeckResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.decks.DeckValidationResponseDto;
import ar.edu.utn.frc.tup.piii.mappers.DeckMapper;
import ar.edu.utn.frc.tup.piii.services.DeckService;
import ar.edu.utn.frc.tup.piii.services.exceptions.DeckInvalidException;
import ar.edu.utn.frc.tup.piii.services.exceptions.DeckNotFoundException;
import jakarta.validation.Valid;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST endpoints for the deck CRUD (RF-04, RF-05 ownership).
 *
 * <p>Identity is resolved through {@link CurrentUserProvider}, never by reading
 * the request directly: when JWT replaces the header-based stub, no controller
 * signature changes.</p>
 */
@RestController
@RequestMapping("/api/v1/decks")
@RequiredArgsConstructor
public class DeckController implements DeckApi {

    private final DeckService deckService;
    private final CurrentUserProvider currentUserProvider;
    private final DeckMapper deckMapper;

    @Override
    @GetMapping
    public List<DeckResponseDto> listDecks() {
        return deckService.listDecks(currentUserProvider.currentUserId());
    }

    @Override
    @GetMapping("/{id}")
    public DeckDetailResponseDto getDeck(@PathVariable("id") Long id) {
        return deckService.getDeck(id, currentUserProvider.currentUserId());
    }

    @Override
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DeckDetailResponseDto createDeck(@RequestBody @Valid DeckRequestDto request) {
        return deckService.createDeck(request, currentUserProvider.currentUser());
    }

    @Override
    @PutMapping("/{id}")
    public DeckDetailResponseDto updateDeck(
            @PathVariable("id") Long id,
            @RequestBody @Valid DeckRequestDto request) {
        return deckService.updateDeck(id, request, currentUserProvider.currentUserId());
    }

    @Override
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteDeck(@PathVariable("id") Long id) {
        deckService.deleteDeck(id, currentUserProvider.currentUserId());
    }

    @Override
    @PostMapping("/{id}/validate")
    public DeckValidationResponseDto validateDeck(@PathVariable("id") Long id) {
        return deckService.validateExistingDeck(id, currentUserProvider.currentUserId());
    }

    // -----------------------------------------------------------------
    // Local exception handlers — scoped to this controller so unrelated
    // @WebMvcTest slices (e.g. CardControllerTest) do not have to bring up
    // DeckMapper just to instantiate a cross-cutting advice.
    // -----------------------------------------------------------------

    @ExceptionHandler(DeckNotFoundException.class)
    public ResponseEntity<ErrorApi> handleDeckNotFound(DeckNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(ErrorApi.builder()
                .timestamp(Instant.now().toString())
                .status(HttpStatus.NOT_FOUND.value())
                .error(HttpStatus.NOT_FOUND.getReasonPhrase())
                .message(ex.getMessage())
                .build());
    }

    @ExceptionHandler(DeckInvalidException.class)
    public ResponseEntity<DeckInvalidResponseDto> handleDeckInvalid(DeckInvalidException ex) {
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY)
                .body(DeckInvalidResponseDto.builder()
                        .timestamp(Instant.now().toString())
                        .status(HttpStatus.UNPROCESSABLE_ENTITY.value())
                        .error(HttpStatus.UNPROCESSABLE_ENTITY.getReasonPhrase())
                        .message("El mazo no cumple las reglas de construcción.")
                        .violations(ex.getViolations().stream()
                                .map(deckMapper::toViolationDto)
                                .toList())
                        .build());
    }
}
