package ar.edu.utn.frc.tup.piii.controllers;

import ar.edu.utn.frc.tup.piii.dtos.common.ErrorApi;
import ar.edu.utn.frc.tup.piii.dtos.decks.DeckDetailResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.decks.DeckInvalidResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.decks.DeckRequestDto;
import ar.edu.utn.frc.tup.piii.dtos.decks.DeckResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.decks.DeckValidationResponseDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;

/**
 * OpenAPI documentation contract for the deck CRUD endpoints (RF-04, RF-05).
 *
 * <p>Holds every Swagger annotation so {@link DeckController} keeps only the
 * Spring wiring and the handler logic — this is what keeps the controller under
 * PMD's {@code ExcessiveImports} threshold (#199). springdoc merges these
 * annotations onto the implementing controller's handler methods, so the
 * generated OpenAPI document is identical to having them inline.</p>
 */
@Tag(name = "Decks", description = "CRUD of decks owned by the current user")
public interface DeckApi {

    /** Shared OpenAPI literals — extracted to dodge PMD's AvoidDuplicateLiterals. */
    String CODE_OK = "200";
    String CODE_NOT_FOUND = "404";
    String DESC_NOT_FOUND = "Deck not found for this user";
    String DESC_DECK_ID = "Deck identifier";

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
    List<DeckResponseDto> listDecks();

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
    DeckDetailResponseDto getDeck(
            @Parameter(description = DESC_DECK_ID, example = "12") Long id);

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
    DeckDetailResponseDto createDeck(DeckRequestDto request);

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
    DeckDetailResponseDto updateDeck(
            @Parameter(description = DESC_DECK_ID, example = "12") Long id,
            DeckRequestDto request);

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
    void deleteDeck(
            @Parameter(description = DESC_DECK_ID, example = "12") Long id);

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
    DeckValidationResponseDto validateDeck(
            @Parameter(description = DESC_DECK_ID, example = "12") Long id);
}
