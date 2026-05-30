package ar.edu.utn.frc.tup.piii.controllers;

import ar.edu.utn.frc.tup.piii.dtos.cards.ImportCardsResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.common.ErrorApi;
import ar.edu.utn.frc.tup.piii.services.CardImportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Administrative endpoints — split from {@link CardController} so they can later
 * be locked down independently (auth/role filters) without touching the public
 * read endpoints.
 */
@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
@Validated
@Tag(name = "Admin", description = "Administrative operations on the local card cache")
public class AdminCardController {

    private final CardImportService cardImportService;

    @Operation(
            operationId = "importCards",
            summary = "Import a pokemontcg.io set into the local card cache",
            description = "Synchronously fetches every card of the given set from "
                    + "pokemontcg.io and upserts the local cache. Idempotent: a "
                    + "second call with the same set returns imported=0, "
                    + "skipped=<count>. Currently only set=xy1 is exercised."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Import finished; payload contains the counters and duration",
                    content = @Content(schema = @Schema(implementation = ImportCardsResponseDto.class))
            ),
            @ApiResponse(
                    responseCode = "502",
                    description = "pokemontcg.io is unreachable or returned an error",
                    content = @Content(schema = @Schema(implementation = ErrorApi.class))
            )
    })
    @PostMapping("/cards/import")
    public ImportCardsResponseDto importCards(
            @Parameter(description = "pokemontcg.io set id", example = "xy1")
            @RequestParam("set") @NotBlank String set) {
        return cardImportService.importSet(set);
    }
}
