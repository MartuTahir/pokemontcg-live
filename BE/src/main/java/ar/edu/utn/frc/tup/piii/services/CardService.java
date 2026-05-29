package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.dtos.cards.CardResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.common.PageResponse;
import ar.edu.utn.frc.tup.piii.engine.model.card.CardType;

/**
 * Application-facing contract for card queries. The controller depends on this
 * abstraction, not on the concrete {@code CardServiceImpl} (Dependency Inversion).
 */
public interface CardService {

    /**
     * Lists cards filtered by the given optional criteria, paginated.
     *
     * @param setCode  set code filter (e.g. {@code "xy1"}); null/blank disables it
     * @param type     card type filter; null disables it
     * @param page     1-indexed page number (1 is the first page)
     * @param size     page size
     */
    PageResponse<CardResponseDto> findCards(String setCode, CardType type, int page, int size);

    /**
     * Returns a single card by its pokemontcg.io id.
     *
     * @throws org.springframework.web.server.ResponseStatusException 404 if not found
     */
    CardResponseDto findById(String id);
}
