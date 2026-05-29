package ar.edu.utn.frc.tup.piii.controllers;

import ar.edu.utn.frc.tup.piii.dtos.cards.CardResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.common.ErrorApi;
import ar.edu.utn.frc.tup.piii.dtos.common.PageResponse;
import ar.edu.utn.frc.tup.piii.engine.model.card.CardType;
import ar.edu.utn.frc.tup.piii.services.CardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST endpoints for the local card catalog. Defined in docs/api-contract.md.
 */
@RestController
@RequestMapping("/api/v1/cards")
@RequiredArgsConstructor
@Tag(name = "Cards", description = "Local cache of cards imported from pokemontcg.io")
public class CardController {

    private final CardService cardService;

    @Operation(
            operationId = "listCards",
            summary = "List cards with optional filters",
            description = "Returns a paginated list of cards from the local cache. "
                    + "Filters (set, type) are AND-combined; omit a filter to ignore it. "
                    + "Pagination is 1-indexed: page=1 is the first page."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Page returned (may be empty if no card matches the filters)",
                    content = @Content(schema = @Schema(implementation = PageResponse.class))
            )
    })
    @GetMapping
    public PageResponse<CardResponseDto> listCards(
            @Parameter(description = "Set code filter, e.g. xy1", example = "xy1")
            @RequestParam(name = "set", required = false) String set,
            @Parameter(description = "Card type filter")
            @RequestParam(name = "type", required = false) CardType type,
            @Parameter(description = "1-indexed page number; defaults to 1", example = "1")
            @RequestParam(name = "page", defaultValue = "1") int page,
            @Parameter(description = "Page size (clamped to 1..100); defaults to 20", example = "20")
            @RequestParam(name = "size", defaultValue = "20") int size) {
        return cardService.findCards(set, type, page, size);
    }

    @Operation(
            operationId = "getCard",
            summary = "Get a card by its pokemontcg.io id"
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Card found",
                    content = @Content(schema = @Schema(implementation = CardResponseDto.class))
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "No card exists with the given id",
                    content = @Content(schema = @Schema(implementation = ErrorApi.class))
            )
    })
    @GetMapping("/{id}")
    public CardResponseDto getCard(
            @Parameter(description = "pokemontcg.io card id, e.g. xy1-1", example = "xy1-1")
            @PathVariable("id") String id) {
        return cardService.findById(id);
    }
}
