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
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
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
@Tag(name = "Decks", description = "CRUD of decks owned by the current user")
public class DeckController {

    private static final String CODE_OK = "200";
    private static final String CODE_NOT_FOUND = "404";
    private static final String DESC_NOT_FOUND = "Deck not found for this user";
    private static final String DESC_DECK_ID = "Deck identifier";

    private final DeckService deckService;
    private final CurrentUserProvider currentUserProvider;
    private final DeckMapper deckMapper;

    @Operation(
            operationId = "listDecks",
            summary = "List the current user's decks",
            description = "Returns a summary projection (name + cardCount + timestamps) "
                    + "for every deck owned by the authenticated user."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = CODE_OK,
                    description = "List of decks owned by the user (may be empty)",
                    content = @Content(schema = @Schema(implementation = DeckResponseDto.class))
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "No user bound to the request",
                    content = @Content(schema = @Schema(implementation = ErrorApi.class))
            )
    })
    @GetMapping
    public List<DeckResponseDto> listDecks() {
        return deckService.listDecks(currentUserProvider.currentUserId());
    }

    @Operation(
            operationId = "getDeck",
            summary = "Get one deck in detail",
            description = "Returns the full composition of a deck owned by the user. "
                    + "Returns 404 when the deck does not exist OR belongs to another user."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = CODE_OK,
                    description = "Deck found and owned by the user",
                    content = @Content(schema = @Schema(implementation = DeckDetailResponseDto.class))
            ),
            @ApiResponse(
                    responseCode = CODE_NOT_FOUND,
                    description = DESC_NOT_FOUND,
                    content = @Content(schema = @Schema(implementation = ErrorApi.class))
            )
    })
    @GetMapping("/{id}")
    public DeckDetailResponseDto getDeck(
            @Parameter(description = DESC_DECK_ID, example = "12")
            @PathVariable("id") Long id) {
        return deckService.getDeck(id, currentUserProvider.currentUserId());
    }

    @Operation(
            operationId = "createDeck",
            summary = "Create a new deck",
            description = "Persists a new deck owned by the authenticated user. "
                    + "Runs the RF-04 DeckValidator before saving; returns 422 with the full "
                    + "list of violations if any rule is broken or a card does not exist."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "201",
                    description = "Deck created",
                    content = @Content(schema = @Schema(implementation = DeckDetailResponseDto.class))
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Malformed request (missing fields, invalid quantities)",
                    content = @Content(schema = @Schema(implementation = ErrorApi.class))
            ),
            @ApiResponse(
                    responseCode = "422",
                    description = "Deck breaks one or more RF-04 rules",
                    content = @Content(schema = @Schema(implementation = DeckInvalidResponseDto.class))
            )
    })
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DeckDetailResponseDto createDeck(@RequestBody @Valid DeckRequestDto request) {
        return deckService.createDeck(request, currentUserProvider.currentUser());
    }

    @Operation(
            operationId = "updateDeck",
            summary = "Fully replace a deck's name and composition",
            description = "PUT semantics: the client sends the desired final state — name plus "
                    + "the complete list of lines. To change only the name, re-send the same "
                    + "lines. Returns 404 when the deck does not exist or is not owned by the "
                    + "user; 422 when the new composition breaks any RF-04 rule."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = CODE_OK,
                    description = "Deck updated",
                    content = @Content(schema = @Schema(implementation = DeckDetailResponseDto.class))
            ),
            @ApiResponse(
                    responseCode = CODE_NOT_FOUND,
                    description = DESC_NOT_FOUND,
                    content = @Content(schema = @Schema(implementation = ErrorApi.class))
            ),
            @ApiResponse(
                    responseCode = "422",
                    description = "Deck breaks one or more RF-04 rules",
                    content = @Content(schema = @Schema(implementation = DeckInvalidResponseDto.class))
            )
    })
    @PutMapping("/{id}")
    public DeckDetailResponseDto updateDeck(
            @Parameter(description = DESC_DECK_ID, example = "12")
            @PathVariable("id") Long id,
            @RequestBody @Valid DeckRequestDto request) {
        return deckService.updateDeck(id, request, currentUserProvider.currentUserId());
    }

    @Operation(
            operationId = "deleteDeck",
            summary = "Delete a deck owned by the user"
    )
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Deck deleted"),
            @ApiResponse(
                    responseCode = CODE_NOT_FOUND,
                    description = DESC_NOT_FOUND,
                    content = @Content(schema = @Schema(implementation = ErrorApi.class))
            )
    })
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteDeck(
            @Parameter(description = DESC_DECK_ID, example = "12")
            @PathVariable("id") Long id) {
        deckService.deleteDeck(id, currentUserProvider.currentUserId());
    }

    @Operation(
            operationId = "validateDeck",
            summary = "Re-run the RF-04 validator on a persisted deck (dry-run)",
            description = "Returns the current validation outcome of the deck without "
                    + "mutating it. Always returns 200 with a {valid, violations} payload — "
                    + "even when the deck breaks rules. 404 only when the deck does not exist "
                    + "or belongs to another user."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = CODE_OK,
                    description = "Validation result (valid + every broken rule)",
                    content = @Content(schema = @Schema(implementation = DeckValidationResponseDto.class))
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "No user bound to the request",
                    content = @Content(schema = @Schema(implementation = ErrorApi.class))
            ),
            @ApiResponse(
                    responseCode = CODE_NOT_FOUND,
                    description = DESC_NOT_FOUND,
                    content = @Content(schema = @Schema(implementation = ErrorApi.class))
            )
    })
    @PostMapping("/{id}/validate")
    public DeckValidationResponseDto validateDeck(
            @Parameter(description = DESC_DECK_ID, example = "12")
            @PathVariable("id") Long id) {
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
