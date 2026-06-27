package ar.edu.utn.frc.tup.piii.controllers;

import ar.edu.utn.frc.tup.piii.dtos.common.ErrorApi;
import ar.edu.utn.frc.tup.piii.dtos.decks.DeckInvalidResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.matches.CardDto;
import ar.edu.utn.frc.tup.piii.dtos.matches.CreateMatchRequestDto;
import ar.edu.utn.frc.tup.piii.dtos.matches.JoinMatchRequestDto;
import ar.edu.utn.frc.tup.piii.dtos.matches.JoinMatchResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.matches.LogEntryDto;
import ar.edu.utn.frc.tup.piii.dtos.matches.MatchCreatedResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.matches.MatchStateDto;
import ar.edu.utn.frc.tup.piii.dtos.matches.OpenMatchResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.matches.SurrenderResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.matches.ws.MatchChatMessageDto;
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

    @Operation(
            operationId = "getMatchState",
            summary = "Get the current match state (filtered to the caller)",
            description = "Returns the match state from the requesting player's perspective: their "
                    + "own hand is revealed, the opponent's hand only as a count (RF-05). If the "
                    + "server lost the in-memory state, it is reconstructed from the last snapshot."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Match state for the caller",
                    content = @Content(schema = @Schema(implementation = MatchStateDto.class))
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "No user bound to the request",
                    content = @Content(schema = @Schema(implementation = ErrorApi.class))
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Match not found, or not visible to this user",
                    content = @Content(schema = @Schema(implementation = ErrorApi.class))
            )
    })
    MatchStateDto getMatchState(Long id);

    @Operation(
            operationId = "getMatchLog",
            summary = "Get the chronological match log",
            description = "Returns the append-only event log of the match in chronological order. "
                    + "Pass fromTurn=N to skip events before turn N."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Log entries (may be empty)",
                    content = @Content(schema = @Schema(implementation = LogEntryDto.class))
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "No user bound to the request",
                    content = @Content(schema = @Schema(implementation = ErrorApi.class))
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Match not found",
                    content = @Content(schema = @Schema(implementation = ErrorApi.class))
            )
    })
    List<LogEntryDto> getMatchLog(Long id, Integer fromTurn);

    @Operation(
            operationId = "getMatchChat",
            summary = "Get the current in-match chat history",
            description = "Returns the bounded chat history for the match from the requesting "
                    + "player's perspective. Only participants can read it, and only while the "
                    + "match is still active."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Chat messages (may be empty)",
                    content = @Content(schema = @Schema(implementation = MatchChatMessageDto.class))
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "No user bound to the request",
                    content = @Content(schema = @Schema(implementation = ErrorApi.class))
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Match not found, or not visible to this user",
                    content = @Content(schema = @Schema(implementation = ErrorApi.class))
            ),
            @ApiResponse(
                    responseCode = "409",
                    description = "Match is not active",
                    content = @Content(schema = @Schema(implementation = ErrorApi.class))
            )
    })
    List<MatchChatMessageDto> getMatchChat(Long id);

    @Operation(
            operationId = "surrenderMatch",
            summary = "Surrender the match",
            description = "The authenticated player resigns: the match is marked FINISHED with the "
                    + "opponent as winner and SURRENDER as the end reason."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Match finished by surrender",
                    content = @Content(schema = @Schema(implementation = SurrenderResponseDto.class))
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "No user bound to the request",
                    content = @Content(schema = @Schema(implementation = ErrorApi.class))
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Match not found, or not visible to this user",
                    content = @Content(schema = @Schema(implementation = ErrorApi.class))
            ),
            @ApiResponse(
                    responseCode = "409",
                    description = "Match already finished or has no opponent yet",
                    content = @Content(schema = @Schema(implementation = ErrorApi.class))
            )
    })
    SurrenderResponseDto surrender(Long id);

    @Operation(
            operationId = "getEligibleDeckCards",
            summary = "Cartas elegibles del mazo para una carta Entrenador",
            description = "Devuelve las cartas del mazo del jugador autenticado que cumplen la "
                    + "condición de la carta Entrenador indicada (Great Ball: Pokémon en top 7; "
                    + "Professor's Letter: Energías Básicas en todo el mazo). Solo válido para "
                    + "trainerCardId = xy1-118 o xy1-123."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Lista de cartas elegibles (puede ser vacía)"),
            @ApiResponse(responseCode = "400", description = "La carta no es de modo deck",
                    content = @Content(schema = @Schema(implementation = ErrorApi.class))),
            @ApiResponse(responseCode = "403", description = "La carta no está en la mano del jugador",
                    content = @Content(schema = @Schema(implementation = ErrorApi.class))),
            @ApiResponse(responseCode = "404", description = "Partida no encontrada o usuario no participante",
                    content = @Content(schema = @Schema(implementation = ErrorApi.class)))
    })
    List<CardDto> getEligibleDeckCards(Long id, String trainerCardId);
}
