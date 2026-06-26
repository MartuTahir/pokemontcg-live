package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.decks.validation.DeckComposition;
import ar.edu.utn.frc.tup.piii.decks.validation.DeckRuleViolation;
import ar.edu.utn.frc.tup.piii.decks.validation.DeckValidationResult;
import ar.edu.utn.frc.tup.piii.decks.validation.DeckValidator;
import ar.edu.utn.frc.tup.piii.dtos.decks.DeckDetailResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.decks.DeckLineRequestDto;
import ar.edu.utn.frc.tup.piii.dtos.decks.DeckRequestDto;
import ar.edu.utn.frc.tup.piii.dtos.decks.DeckResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.decks.DeckValidationResponseDto;
import ar.edu.utn.frc.tup.piii.entities.CardEntity;
import ar.edu.utn.frc.tup.piii.entities.DeckCardEntity;
import ar.edu.utn.frc.tup.piii.entities.DeckCardId;
import ar.edu.utn.frc.tup.piii.entities.DeckEntity;
import ar.edu.utn.frc.tup.piii.entities.UserEntity;
import ar.edu.utn.frc.tup.piii.mappers.DeckMapper;
import ar.edu.utn.frc.tup.piii.repositories.CardRepository;
import ar.edu.utn.frc.tup.piii.repositories.DeckRepository;
import ar.edu.utn.frc.tup.piii.services.DeckService;
import ar.edu.utn.frc.tup.piii.services.exceptions.DeckInvalidException;
import ar.edu.utn.frc.tup.piii.services.exceptions.DeckNotFoundException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class DeckServiceImpl implements DeckService {

    private final DeckRepository deckRepository;
    private final CardRepository cardRepository;
    private final DeckValidator deckValidator;
    private final DeckMapper deckMapper;

    @Override
    @Transactional(readOnly = true)
    public List<DeckResponseDto> listDecks(Long userId) {
        return deckRepository.findByUserIdAndDeletedFalse(userId).stream()
                .map(deckMapper::toResponseDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public DeckDetailResponseDto getDeck(Long deckId, Long userId) {
        DeckEntity deck = loadOwnedDeck(deckId, userId);
        return deckMapper.toDetailResponseDto(deck);
    }

    @Override
    public DeckDetailResponseDto createDeck(DeckRequestDto request, UserEntity owner) {
        Map<String, CardEntity> cards = resolveRequestedCards(request);
        DeckEntity deck = DeckEntity.builder()
                .user(owner)
                .name(request.getName().trim())
                .cards(new ArrayList<>())
                .build();
        attachLines(deck, request, cards);
        runDeckValidator(deck);
        DeckEntity saved = deckRepository.save(deck);
        return deckMapper.toDetailResponseDto(saved);
    }

    @Override
    public DeckDetailResponseDto updateDeck(Long deckId, DeckRequestDto request, Long userId) {
        DeckEntity deck = loadOwnedDeck(deckId, userId);
        Map<String, CardEntity> cards = resolveRequestedCards(request);
        deck.setName(request.getName().trim());
        // Mutate the existing collection so Hibernate tracks the orphan removal
        // properly. Re-assigning with setCards(...) breaks orphan removal under
        // cascade=ALL + orphanRemoval=true and leaves stale rows in deck_cards.
        deck.getCards().clear();
        // Flush orphan removals before creating replacement rows with the
        // same (deck_id, card_id) identifier in Hibernate's persistence context.
        deckRepository.flush();
        attachLines(deck, request, cards);
        runDeckValidator(deck);
        // No explicit save: the entity is managed in this transaction, so
        // dirty checking flushes the mutation on commit.
        return deckMapper.toDetailResponseDto(deck);
    }

    @Override
    public void deleteDeck(Long deckId, Long userId) {
        DeckEntity deck = loadOwnedDeck(deckId, userId);
        deck.setDeleted(true);
    }

    @Override
    @Transactional(readOnly = true)
    public DeckValidationResponseDto validateExistingDeck(Long deckId, Long userId) {
        DeckEntity deck = loadOwnedDeck(deckId, userId);
        DeckComposition composition = deckMapper.toComposition(deck);
        DeckValidationResult result = deckValidator.validate(composition);
        return DeckValidationResponseDto.builder()
                .valid(result.valid())
                .violations(result.violations().stream()
                        .map(deckMapper::toViolationDto)
                        .toList())
                .build();
    }

    // ---- helpers -----------------------------------------------------------

    private DeckEntity loadOwnedDeck(Long deckId, Long userId) {
        return deckRepository.findByIdAndUserIdAndDeletedFalse(deckId, userId)
                .orElseThrow(() -> new DeckNotFoundException(
                        "Mazo " + deckId + " no encontrado para el usuario."));
    }

    /**
     * Resolves every {@code cardId} referenced by the request to a managed
     * {@link CardEntity}. Rejects duplicate lines and unknown cardIds with a
     * single 422 carrying all the offending entries.
     */
    private Map<String, CardEntity> resolveRequestedCards(DeckRequestDto request) {
        List<DeckRuleViolation> violations = new ArrayList<>();

        List<String> requested = request.getLines().stream()
                .map(DeckLineRequestDto::getCardId)
                .toList();
        Set<String> distinct = new HashSet<>();
        Set<String> duplicates = new HashSet<>();
        for (String id : requested) {
            if (!distinct.add(id)) {
                duplicates.add(id);
            }
        }
        duplicates.forEach(id -> violations.add(new DeckRuleViolation(null,
                "La carta '" + id + "' aparece en más de una línea: agrupala en una sola con su cantidad total.")));

        List<CardEntity> found = cardRepository.findAllById(distinct);
        Map<String, CardEntity> byId = found.stream()
                .collect(Collectors.toMap(CardEntity::getId, c -> c));
        distinct.stream()
                .filter(id -> !byId.containsKey(id))
                .forEach(id -> violations.add(new DeckRuleViolation(null,
                        "La carta '" + id + "' no existe en el catálogo.")));

        if (!violations.isEmpty()) {
            throw new DeckInvalidException(violations);
        }
        return byId;
    }

    private void attachLines(DeckEntity deck, DeckRequestDto request, Map<String, CardEntity> cards) {
        for (DeckLineRequestDto line : request.getLines()) {
            CardEntity card = cards.get(line.getCardId());
            DeckCardEntity dc = DeckCardEntity.builder()
                    .id(new DeckCardId(null, card.getId()))
                    .card(card)
                    .quantity(line.getQuantity())
                    .build();
            deck.addCard(dc);
        }
    }

    private void runDeckValidator(DeckEntity deck) {
        DeckComposition composition = deckMapper.toComposition(deck);
        DeckValidationResult result = deckValidator.validate(composition);
        if (!result.valid()) {
            throw new DeckInvalidException(result.violations());
        }
    }
}
