package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.dtos.cards.AttackResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.cards.CardResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.common.PageResponse;
import ar.edu.utn.frc.tup.piii.entities.CardEntity;
import ar.edu.utn.frc.tup.piii.engine.model.card.CardType;
import ar.edu.utn.frc.tup.piii.repositories.CardRepository;
import ar.edu.utn.frc.tup.piii.services.CardService;
import ar.edu.utn.frc.tup.piii.services.specs.CardSpecifications;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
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

    private static final TypeReference<List<AttackResponseDto>> ATTACK_LIST_TYPE =
            new TypeReference<>() { };

    private final CardRepository cardRepository;
    private final ModelMapper modelMapper;
    private final ObjectMapper objectMapper;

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
        CardResponseDto dto = modelMapper.map(entity, CardResponseDto.class);
        dto.setAttacks(parseAttacks(entity.getAttacksJson()));
        return dto;
    }

    /**
     * Deserializes the {@code attacks_json} blob into the public DTO list.
     * Trainer and Energy cards have no attacks; null and blank both surface
     * as an empty list so the FE always receives an array.
     */
    private List<AttackResponseDto> parseAttacks(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, ATTACK_LIST_TYPE);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException(
                    "Malformed attacks_json in cards table; failed to deserialize", ex);
        }
    }
}
