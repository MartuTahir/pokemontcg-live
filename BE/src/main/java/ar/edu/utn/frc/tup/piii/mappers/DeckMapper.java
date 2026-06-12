package ar.edu.utn.frc.tup.piii.mappers;

import ar.edu.utn.frc.tup.piii.decks.validation.DeckComposition;
import ar.edu.utn.frc.tup.piii.decks.validation.DeckLine;
import ar.edu.utn.frc.tup.piii.dtos.cards.AttackResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.cards.CardResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.decks.DeckDetailResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.decks.DeckLineResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.decks.DeckResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.decks.DeckRuleViolationDto;
import ar.edu.utn.frc.tup.piii.entities.CardEntity;
import ar.edu.utn.frc.tup.piii.entities.DeckCardEntity;
import ar.edu.utn.frc.tup.piii.entities.DeckEntity;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Component;

/**
 * Translates between {@link DeckEntity} (persistence) and the deck DTOs
 * (transport), and between {@link DeckEntity} and the {@link DeckComposition}
 * the {@code DeckValidator} consumes.
 *
 * <p>Kept as a standalone {@code @Component} (Single Responsibility Principle):
 * the service orchestrates business rules and persistence; this class only
 * translates shapes.</p>
 */
@Component
@RequiredArgsConstructor
public class DeckMapper {

    private static final TypeReference<List<AttackResponseDto>> ATTACK_LIST_TYPE =
            new TypeReference<>() { };

    private final ModelMapper modelMapper;
    private final ObjectMapper objectMapper;

    /** Summary projection — used by the list endpoint. */
    public DeckResponseDto toResponseDto(DeckEntity deck) {
        int cardCount = deck.getCards().stream().mapToInt(DeckCardEntity::getQuantity).sum();
        return DeckResponseDto.builder()
                .id(deck.getId())
                .name(deck.getName())
                .cardCount(cardCount)
                .createdAt(deck.getCreatedAt())
                .updatedAt(deck.getUpdatedAt())
                .build();
    }

    /** Full projection — used by the detail endpoint, includes every card line. */
    public DeckDetailResponseDto toDetailResponseDto(DeckEntity deck) {
        List<DeckLineResponseDto> lines = deck.getCards().stream()
                .map(this::toLineResponseDto)
                .toList();
        return DeckDetailResponseDto.builder()
                .id(deck.getId())
                .name(deck.getName())
                .lines(lines)
                .createdAt(deck.getCreatedAt())
                .updatedAt(deck.getUpdatedAt())
                .build();
    }

    /**
     * Projection consumed by the {@code DeckValidator}: each line carries
     * {@code cardName} (copy limits are by name, not id) and {@link
     * ar.edu.utn.frc.tup.piii.engine.model.card.CardType}.
     */
    public DeckComposition toComposition(DeckEntity deck) {
        List<DeckLine> lines = deck.getCards().stream()
                .map(dc -> new DeckLine(
                        dc.getCard().getName(),
                        dc.getCard().getType(),
                        dc.getQuantity()))
                .toList();
        return new DeckComposition(lines);
    }

    /** Build a {@link DeckComposition} from raw {@link CardEntity} + qty pairs. */
    public DeckComposition toComposition(List<CardEntity> cards, List<Integer> quantities) {
        List<DeckLine> lines = new java.util.ArrayList<>();
        for (int i = 0; i < cards.size(); i++) {
            CardEntity c = cards.get(i);
            lines.add(new DeckLine(c.getName(), c.getType(), quantities.get(i)));
        }
        return new DeckComposition(lines);
    }

    public DeckRuleViolationDto toViolationDto(
            ar.edu.utn.frc.tup.piii.decks.validation.DeckRuleViolation v) {
        return DeckRuleViolationDto.builder()
                .rule(v.rule())
                .message(v.message())
                .build();
    }

    private DeckLineResponseDto toLineResponseDto(DeckCardEntity dc) {
        return DeckLineResponseDto.builder()
                .card(toCardResponseDto(dc.getCard()))
                .quantity(dc.getQuantity())
                .build();
    }

    /**
     * Mirrors {@code CardServiceImpl.toDto}: most fields are a straight
     * ModelMapper copy, the {@code attacks} list is parsed from the JSON blob
     * the importer stores. Logic duplicated here on purpose to keep #68
     * decoupled from the cards service; a future refactor can promote this to
     * a shared {@code CardMapper}.
     */
    private CardResponseDto toCardResponseDto(CardEntity entity) {
        CardResponseDto dto = modelMapper.map(entity, CardResponseDto.class);
        dto.setAttacks(parseAttacks(entity.getAttacksJson()));
        return dto;
    }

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
