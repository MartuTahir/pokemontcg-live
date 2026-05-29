package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.dtos.cards.CardResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.common.PageResponse;
import ar.edu.utn.frc.tup.piii.entities.CardEntity;
import ar.edu.utn.frc.tup.piii.engine.model.card.CardType;
import ar.edu.utn.frc.tup.piii.repositories.CardRepository;
import ar.edu.utn.frc.tup.piii.services.CardService;
import ar.edu.utn.frc.tup.piii.services.specs.CardSpecifications;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class CardServiceImpl implements CardService {

    private static final int DEFAULT_PAGE = 1;
    private static final int DEFAULT_SIZE = 20;
    private static final int MAX_SIZE = 100;

    private final CardRepository cardRepository;
    private final ModelMapper modelMapper;

    @Override
    public PageResponse<CardResponseDto> findCards(String setCode, CardType type, int page, int size) {
        Pageable pageable = toPageable(page, size);
        Specification<CardEntity> spec = Specification
                .where(CardSpecifications.hasSetCode(setCode))
                .and(CardSpecifications.hasType(type));

        Page<CardEntity> result = cardRepository.findAll(spec, pageable);
        List<CardResponseDto> mapped = result.getContent().stream()
                .map(this::toDto)
                .toList();

        return PageResponse.fromSpringPage(result, mapped);
    }

    @Override
    public CardResponseDto findById(String id) {
        return cardRepository.findById(id)
                .map(this::toDto)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Card not found: " + id));
    }

    /**
     * Clamps inputs and translates the 1-indexed API page number to the
     * 0-indexed page that Spring Data expects.
     */
    private Pageable toPageable(int page, int size) {
        int safePage = Math.max(page, DEFAULT_PAGE);
        int safeSize = (size <= 0) ? DEFAULT_SIZE : Math.min(size, MAX_SIZE);
        return PageRequest.of(safePage - 1, safeSize, Sort.by("id"));
    }

    private CardResponseDto toDto(CardEntity entity) {
        return modelMapper.map(entity, CardResponseDto.class);
    }
}
