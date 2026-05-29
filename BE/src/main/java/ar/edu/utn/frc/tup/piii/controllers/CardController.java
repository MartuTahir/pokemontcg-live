package ar.edu.utn.frc.tup.piii.controllers;

import ar.edu.utn.frc.tup.piii.dtos.cards.CardResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.common.PageResponse;
import ar.edu.utn.frc.tup.piii.entities.CardType;
import ar.edu.utn.frc.tup.piii.services.CardService;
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
public class CardController {

    private final CardService cardService;

    @GetMapping
    public PageResponse<CardResponseDto> listCards(
            @RequestParam(name = "set", required = false) String set,
            @RequestParam(name = "type", required = false) CardType type,
            @RequestParam(name = "page", defaultValue = "1") int page,
            @RequestParam(name = "size", defaultValue = "20") int size) {
        return cardService.findCards(set, type, page, size);
    }

    @GetMapping("/{id}")
    public CardResponseDto getCard(@PathVariable("id") String id) {
        return cardService.findById(id);
    }
}
