package ar.edu.utn.frc.tup.piii.controllers;

import ar.edu.utn.frc.tup.piii.dtos.common.ErrorApi;
import ar.edu.utn.frc.tup.piii.dtos.decks.DeckInvalidResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.matches.CreateMatchRequestDto;
import ar.edu.utn.frc.tup.piii.dtos.matches.JoinMatchRequestDto;
import ar.edu.utn.frc.tup.piii.dtos.matches.JoinMatchResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.matches.MatchCreatedResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.matches.OpenMatchResponseDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;

/**
 * OpenAPI documentation contract for the matchmaking create/list endpoints
 * (Fase 4, #124). Keeps the Swagger annotations off {@link MatchController} so
 * the controller stays small (same pattern as {@code DeckApi}). springdoc merges
 * these onto the implementing handler methods.
 */
@Tag(name = "Matches", description = "Match creation and lobby listing")
public interface MatchApi {

    @Operation(
            operationId = "createMatch",
            summary = "Create a new match (WAITING)",
            description = "Creates a match owned by the authenticated user (Player ONE) with the "
                    + "given deck and leaves it WAITING for a second player. The deck must belong "
                    + "to the user and be a valid RF-04 deck."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "201",
                    description = "Match created",
                    content = @Content(schema = @Schema(implementation = MatchCreatedResponseDto.class))
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Malformed request (missing deckId)",
                    content = @Content(schema = @Schema(implementation = ErrorApi.class))
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "No user bound to the request",
                    content = @Content(schema = @Schema(implementation = ErrorApi.class))
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Deck not found for this user",
                    content = @Content(schema = @Schema(implementation = ErrorApi.class))
            ),
            @ApiResponse(
                    responseCode = "422",
                    description = "Deck breaks one or more RF-04 rules",
                    content = @Content(schema = @Schema(implementation = DeckInvalidResponseDto.class))
            )
    })
    MatchCreatedResponseDto createMatch(CreateMatchRequestDto request);

    @Operation(
            operationId = "listOpenMatches",
            summary = "List matches waiting for a second player",
            description = "Returns the matches in WAITING that the authenticated user can join "
                    + "(their own matches are excluded)."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Open matches (may be empty)",
                    content = @Content(schema = @Schema(implementation = OpenMatchResponseDto.class))
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "No user bound to the request",
                    content = @Content(schema = @Schema(implementation = ErrorApi.class))
            )
    })
    List<OpenMatchResponseDto> listOpenMatches();

    @Operation(
            operationId = "joinMatch",
            summary = "Join a match as the second player (WAITING -> SETUP)",
            description = "Registers the authenticated user as Player TWO of a WAITING match with "
                    + "the given deck and transitions the match to SETUP. The deck must belong to "
                    + "the user and be a valid RF-04 deck. You cannot join your own match."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Joined; match is now in SETUP",
                    content = @Content(schema = @Schema(implementation = JoinMatchResponseDto.class))
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Malformed request (missing deckId)",
                    content = @Content(schema = @Schema(implementation = ErrorApi.class))
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "No user bound to the request",
                    content = @Content(schema = @Schema(implementation = ErrorApi.class))
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Match not found, or deck not found for this user",
                    content = @Content(schema = @Schema(implementation = ErrorApi.class))
            ),
            @ApiResponse(
                    responseCode = "409",
                    description = "Match is full / not WAITING, or it is your own match",
                    content = @Content(schema = @Schema(implementation = ErrorApi.class))
            ),
            @ApiResponse(
                    responseCode = "422",
                    description = "Deck breaks one or more RF-04 rules",
                    content = @Content(schema = @Schema(implementation = DeckInvalidResponseDto.class))
            )
    })
    JoinMatchResponseDto joinMatch(Long id, JoinMatchRequestDto request);
}
