package ar.edu.utn.frc.tup.piii.controllers;

import ar.edu.utn.frc.tup.piii.auth.CurrentUserProvider;
import ar.edu.utn.frc.tup.piii.dtos.common.ErrorApi;
import ar.edu.utn.frc.tup.piii.dtos.decks.DeckInvalidResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.matches.CreateMatchRequestDto;
import ar.edu.utn.frc.tup.piii.dtos.matches.MatchCreatedResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.matches.OpenMatchResponseDto;
import ar.edu.utn.frc.tup.piii.mappers.DeckMapper;
import ar.edu.utn.frc.tup.piii.services.MatchService;
import ar.edu.utn.frc.tup.piii.services.exceptions.DeckInvalidException;
import ar.edu.utn.frc.tup.piii.services.exceptions.DeckNotFoundException;
import jakarta.validation.Valid;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST endpoints for match creation and lobby listing (Fase 4, #124).
 *
 * <p>Identity is resolved through {@link CurrentUserProvider}. The deck checks
 * reuse the deck flow's exceptions ({@link DeckNotFoundException} → 404,
 * {@link DeckInvalidException} → 422); they are mapped locally here — same as
 * {@code DeckController} — so unrelated controller slices stay decoupled from
 * the deck advice.</p>
 */
@RestController
@RequestMapping("/api/v1/matches")
@RequiredArgsConstructor
public class MatchController implements MatchApi {

    private final MatchService matchService;
    private final CurrentUserProvider currentUserProvider;
    private final DeckMapper deckMapper;

    @Override
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MatchCreatedResponseDto createMatch(@RequestBody @Valid CreateMatchRequestDto request) {
        return matchService.createMatch(request.getDeckId(), currentUserProvider.currentUser());
    }

    @Override
    @GetMapping("/open")
    public List<OpenMatchResponseDto> listOpenMatches() {
        return matchService.listOpenMatches(currentUserProvider.currentUserId());
    }

    // -----------------------------------------------------------------
    // Local exception handlers — the deck check reuses the deck flow's
    // exceptions; mapping them here (instead of globally) keeps slices that
    // never touch decks free of the DeckMapper dependency, mirroring
    // DeckController's decision.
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
