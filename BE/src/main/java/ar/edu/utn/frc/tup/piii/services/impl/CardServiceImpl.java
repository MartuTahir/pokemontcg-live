package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.clients.tcgdex.dto.TcgDexAttackDto;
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
import java.util.ArrayList;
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

    private static final TypeReference<List<TcgDexAttackDto>> TCGDEX_ATTACK_LIST_TYPE =
            new TypeReference<>() { };

    private final CardRepository cardRepository;
    private final ModelMapper modelMapper;
    private final ObjectMapper objectMapper;

    @Override
    public PageResponse<CardResponseDto> findCards(String setCode, CardType type, int page, int size) {
        Pageable pageable = toPageable(page, size);
        Specification<CardEntity> spec = Specification
                .where(CardSpecifications.bySetCode(setCode))
                .and(CardSpecifications.byType(type));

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
        List<AttackResponseDto> en = parseAttacks(entity.getAttacksJson());
        List<TcgDexAttackDto> es = parseEsAttacks(entity.getAttacksJsonEs());
        dto.setAttacks(mergeAttacks(en, es));
        return dto;
    }

    private List<TcgDexAttackDto> parseEsAttacks(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, TCGDEX_ATTACK_LIST_TYPE);
        } catch (JsonProcessingException ex) {
            return List.of();
        }
    }

    private List<AttackResponseDto> mergeAttacks(List<AttackResponseDto> en,
                                                  List<TcgDexAttackDto> es) {
        if (es.isEmpty()) {
            return en;
        }
        List<AttackResponseDto> merged = new ArrayList<>(en.size());
        for (int i = 0; i < en.size(); i++) {
            AttackResponseDto e = en.get(i);
            TcgDexAttackDto s = i < es.size() ? es.get(i) : null;
            merged.add(AttackResponseDto.builder()
                    .name(e.getName())
                    .cost(e.getCost())
                    .damage(e.getDamage())
                    .text(e.getText())
                    .nameEs(s != null ? s.name() : null)
                    .textEs(s != null ? s.effect() : null)
                    .build());
        }
        return merged;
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
