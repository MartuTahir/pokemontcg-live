package ar.edu.utn.frc.tup.piii.services.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.edu.utn.frc.tup.piii.decks.validation.DeckComposition;
import ar.edu.utn.frc.tup.piii.decks.validation.DeckRule;
import ar.edu.utn.frc.tup.piii.decks.validation.DeckRuleViolation;
import ar.edu.utn.frc.tup.piii.decks.validation.DeckValidationResult;
import ar.edu.utn.frc.tup.piii.decks.validation.DeckValidator;
import ar.edu.utn.frc.tup.piii.dtos.decks.DeckDetailResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.decks.DeckLineRequestDto;
import ar.edu.utn.frc.tup.piii.dtos.decks.DeckRequestDto;
import ar.edu.utn.frc.tup.piii.dtos.decks.DeckResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.decks.DeckValidationResponseDto;
import ar.edu.utn.frc.tup.piii.engine.model.card.CardType;
import ar.edu.utn.frc.tup.piii.entities.CardEntity;
import ar.edu.utn.frc.tup.piii.entities.DeckCardEntity;
import ar.edu.utn.frc.tup.piii.entities.DeckCardId;
import ar.edu.utn.frc.tup.piii.entities.DeckEntity;
import ar.edu.utn.frc.tup.piii.entities.UserEntity;
import ar.edu.utn.frc.tup.piii.mappers.DeckMapper;
import ar.edu.utn.frc.tup.piii.repositories.CardRepository;
import ar.edu.utn.frc.tup.piii.repositories.DeckRepository;
import ar.edu.utn.frc.tup.piii.services.exceptions.DeckInvalidException;
import ar.edu.utn.frc.tup.piii.services.exceptions.DeckNotFoundException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.modelmapper.ModelMapper;

/**
 * Unit coverage of {@link DeckServiceImpl}. Repositories and {@link DeckValidator}
 * are mocked so each test isolates one rule of the service contract; the
 * {@link DeckMapper} is exercised for real (it is pure translation logic) so the
 * shape assertions on the responses are end-to-end inside the service layer.
 */
@ExtendWith(MockitoExtension.class)
class DeckServiceImplTest {

    @Mock
    private DeckRepository deckRepository;

    @Mock
    private CardRepository cardRepository;

    @Mock
    private DeckValidator deckValidator;

    @Spy
    private DeckMapper deckMapper = new DeckMapper(new ModelMapper(), new ObjectMapper());

    @InjectMocks
    private DeckServiceImpl service;

    private UserEntity owner;
    private CardEntity venusaur;
    private CardEntity bulbasaur;

    @BeforeEach
    void setUp() {
        owner = UserEntity.builder().id(42L).username("jero").build();
        venusaur = card("xy1-1", "Venusaur-EX", CardType.POKEMON_EX);
        bulbasaur = card("xy1-2", "Bulbasaur", CardType.POKEMON_BASICO);
    }

    // ===================================================================
    // list
    // ===================================================================

    @Nested
    @DisplayName("listDecks")
    class ListDecks {

        @Test
        @DisplayName("delega en findByUserIdAndDeletedFalse y mapea cada deck a su DTO")
        void delegatesAndMaps() {
            DeckEntity d1 = deckEntity(1L, "mazo 1");
            DeckEntity d2 = deckEntity(2L, "mazo 2");
            when(deckRepository.findByUserIdAndDeletedFalse(owner.getId())).thenReturn(List.of(d1, d2));

            List<DeckResponseDto> result = service.listDecks(owner.getId());

            assertThat(result).hasSize(2)
                    .extracting(DeckResponseDto::getName)
                    .containsExactly("mazo 1", "mazo 2");
        }

        @Test
        @DisplayName("usuario sin mazos → lista vacía")
        void emptyWhenUserHasNoDecks() {
            when(deckRepository.findByUserIdAndDeletedFalse(owner.getId())).thenReturn(List.of());

            assertThat(service.listDecks(owner.getId())).isEmpty();
        }
    }

    // ===================================================================
    // get by id
    // ===================================================================

    @Nested
    @DisplayName("getDeck")
    class GetDeck {

        @Test
        @DisplayName("devuelve detalle cuando el mazo existe y es del usuario")
        void happy() {
            DeckEntity d = deckEntity(1L, "mazo");
            when(deckRepository.findByIdAndUserIdAndDeletedFalse(1L, owner.getId())).thenReturn(Optional.of(d));

            DeckDetailResponseDto dto = service.getDeck(1L, owner.getId());

            assertThat(dto.getName()).isEqualTo("mazo");
        }

        @Test
        @DisplayName("mazo de otro usuario → 404 vía DeckNotFoundException")
        void notFoundIfOwnedByAnother() {
            when(deckRepository.findByIdAndUserIdAndDeletedFalse(1L, owner.getId())).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.getDeck(1L, owner.getId()))
                    .isInstanceOf(DeckNotFoundException.class);
        }
    }

    // ===================================================================
    // create
    // ===================================================================

    @Nested
    @DisplayName("createDeck")
    class CreateDeck {

        @Test
        @DisplayName("válido → persiste y devuelve el detalle")
        void happy() {
            DeckRequestDto request = request("mazo nuevo", line("xy1-1", 4), line("xy1-2", 1));
            when(cardRepository.findAllById(any())).thenReturn(List.of(venusaur, bulbasaur));
            when(deckValidator.validate(any())).thenReturn(DeckValidationResult.passed());
            when(deckRepository.save(any())).thenAnswer(invocation -> {
                DeckEntity arg = invocation.getArgument(0);
                arg.setId(99L);
                arg.setCreatedAt(LocalDateTime.now());
                arg.setUpdatedAt(LocalDateTime.now());
                return arg;
            });

            DeckDetailResponseDto dto = service.createDeck(request, owner);

            assertThat(dto.getId()).isEqualTo(99L);
            assertThat(dto.getName()).isEqualTo("mazo nuevo");
            assertThat(dto.getLines()).hasSize(2);

            ArgumentCaptor<DeckEntity> captor = ArgumentCaptor.forClass(DeckEntity.class);
            verify(deckRepository).save(captor.capture());
            assertThat(captor.getValue().getUser()).isEqualTo(owner);
            assertThat(captor.getValue().getCards()).hasSize(2);
        }

        @Test
        @DisplayName("DeckValidator falla → 422 con violaciones, NO persiste")
        void validatorFails() {
            DeckRequestDto request = request("mazo chico", line("xy1-2", 1));
            when(cardRepository.findAllById(any())).thenReturn(List.of(bulbasaur));
            DeckRuleViolation v = new DeckRuleViolation(DeckRule.SIZE_60,
                    "El mazo debe tener exactamente 60 cartas (tiene 1).");
            when(deckValidator.validate(any())).thenReturn(DeckValidationResult.failed(List.of(v)));

            assertThatThrownBy(() -> service.createDeck(request, owner))
                    .isInstanceOf(DeckInvalidException.class)
                    .extracting("violations")
                    .asList()
                    .containsExactly(v);

            verify(deckRepository, org.mockito.Mockito.never()).save(any());
        }

        @Test
        @DisplayName("cardId inexistente → 422, no llega al validador")
        void unknownCardId() {
            DeckRequestDto request = request("mazo raro", line("xy1-999", 1));
            when(cardRepository.findAllById(any())).thenReturn(List.of());

            assertThatThrownBy(() -> service.createDeck(request, owner))
                    .isInstanceOf(DeckInvalidException.class)
                    .extracting(ex -> ((DeckInvalidException) ex).getViolations())
                    .asList()
                    .anyMatch(o -> ((DeckRuleViolation) o).message().contains("xy1-999"));

            verify(deckValidator, org.mockito.Mockito.never()).validate(any());
            verify(deckRepository, org.mockito.Mockito.never()).save(any());
        }

        @Test
        @DisplayName("líneas duplicadas para el mismo cardId → 422")
        void duplicateCardLines() {
            DeckRequestDto request = request("dupes", line("xy1-2", 1), line("xy1-2", 1));
            when(cardRepository.findAllById(any())).thenReturn(List.of(bulbasaur));

            assertThatThrownBy(() -> service.createDeck(request, owner))
                    .isInstanceOf(DeckInvalidException.class)
                    .extracting(ex -> ((DeckInvalidException) ex).getViolations())
                    .asList()
                    .anyMatch(o -> ((DeckRuleViolation) o).message().contains("más de una línea"));

            verify(deckRepository, org.mockito.Mockito.never()).save(any());
        }
    }

    // ===================================================================
    // update
    // ===================================================================

    @Nested
    @DisplayName("updateDeck")
    class UpdateDeck {

        @Test
        @DisplayName("happy → muta nombre + composición sobre la misma entidad")
        void happy() {
            DeckEntity existing = deckEntity(7L, "viejo nombre");
            existing.addCard(deckCard(existing, venusaur, 2));
            when(deckRepository.findByIdAndUserIdAndDeletedFalse(7L, owner.getId())).thenReturn(Optional.of(existing));
            when(cardRepository.findAllById(any())).thenReturn(List.of(bulbasaur));
            when(deckValidator.validate(any())).thenReturn(DeckValidationResult.passed());

            DeckRequestDto request = request("nuevo nombre", line("xy1-2", 1));
            DeckDetailResponseDto dto = service.updateDeck(7L, request, owner.getId());

            assertThat(dto.getName()).isEqualTo("nuevo nombre");
            assertThat(existing.getName()).isEqualTo("nuevo nombre");
            assertThat(existing.getCards()).hasSize(1);
            assertThat(existing.getCards().get(0).getCard().getId()).isEqualTo("xy1-2");
        }

        @Test
        @DisplayName("flushea las líneas eliminadas antes de reutilizar una carta")
        void flushesAfterClearBeforeReusingACard() {
            DeckEntity existing = deckEntity(7L, "viejo nombre");
            existing.addCard(deckCard(existing, venusaur, 2));
            when(deckRepository.findByIdAndUserIdAndDeletedFalse(7L, owner.getId())).thenReturn(Optional.of(existing));
            when(cardRepository.findAllById(any())).thenReturn(List.of(venusaur));
            when(deckValidator.validate(any())).thenReturn(DeckValidationResult.passed());

            service.updateDeck(7L, request("nuevo nombre", line("xy1-1", 4)), owner.getId());

            verify(deckRepository).flush();
        }

        @Test
        @DisplayName("no mazo del usuario → DeckNotFoundException")
        void notFound() {
            when(deckRepository.findByIdAndUserIdAndDeletedFalse(7L, owner.getId())).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.updateDeck(7L, request("x", line("xy1-2", 1)), owner.getId()))
                    .isInstanceOf(DeckNotFoundException.class);
        }

        @Test
        @DisplayName("nueva composición inválida → 422 propaga las violaciones del validator")
        void validatorFailsOnUpdate() {
            DeckEntity existing = deckEntity(7L, "old");
            when(deckRepository.findByIdAndUserIdAndDeletedFalse(7L, owner.getId())).thenReturn(Optional.of(existing));
            when(cardRepository.findAllById(any())).thenReturn(List.of(bulbasaur));
            DeckRuleViolation v = new DeckRuleViolation(DeckRule.MIN_ONE_BASIC, "x");
            when(deckValidator.validate(any())).thenReturn(DeckValidationResult.failed(List.of(v)));

            assertThatThrownBy(() -> service.updateDeck(7L, request("new", line("xy1-2", 1)), owner.getId()))
                    .isInstanceOf(DeckInvalidException.class);
        }
    }

    // ===================================================================
    // delete
    // ===================================================================

    @Nested
    @DisplayName("deleteDeck")
    class DeleteDeck {

        @Test
        @DisplayName("happy → marca deleted=true sin llamar a deckRepository.delete")
        void happy() {
            DeckEntity existing = deckEntity(5L, "x");
            when(deckRepository.findByIdAndUserIdAndDeletedFalse(5L, owner.getId())).thenReturn(Optional.of(existing));

            service.deleteDeck(5L, owner.getId());

            assertThat(existing.isDeleted()).isTrue();
            verify(deckRepository, org.mockito.Mockito.never()).delete(any(DeckEntity.class));
        }

        @Test
        @DisplayName("no mazo del usuario → 404, deleted no cambia")
        void notFound() {
            when(deckRepository.findByIdAndUserIdAndDeletedFalse(5L, owner.getId())).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.deleteDeck(5L, owner.getId()))
                    .isInstanceOf(DeckNotFoundException.class);

            verify(deckRepository, org.mockito.Mockito.never()).delete(any(DeckEntity.class));
        }
    }

    // ===================================================================
    // validateExistingDeck
    // ===================================================================

    @Nested
    @DisplayName("validateExistingDeck")
    class ValidateExistingDeck {

        @Test
        @DisplayName("mazo válido → valid=true y violations vacío")
        void happy() {
            DeckEntity existing = deckEntity(7L, "valido");
            existing.addCard(deckCard(existing, bulbasaur, 3));
            when(deckRepository.findByIdAndUserIdAndDeletedFalse(7L, owner.getId())).thenReturn(Optional.of(existing));
            when(deckValidator.validate(any(DeckComposition.class)))
                    .thenReturn(DeckValidationResult.passed());

            DeckValidationResponseDto result = service.validateExistingDeck(7L, owner.getId());

            assertThat(result.isValid()).isTrue();
            assertThat(result.getViolations()).isEmpty();
        }

        @Test
        @DisplayName("mazo inválido → 200 con valid=false y la lista de violations (NO lanza excepción)")
        void invalidDeckReturnsViolations() {
            DeckEntity existing = deckEntity(7L, "invalido");
            existing.addCard(deckCard(existing, bulbasaur, 3));
            when(deckRepository.findByIdAndUserIdAndDeletedFalse(7L, owner.getId())).thenReturn(Optional.of(existing));
            when(deckValidator.validate(any(DeckComposition.class))).thenReturn(
                    DeckValidationResult.failed(List.of(
                            new DeckRuleViolation(DeckRule.SIZE_60, "El mazo debe tener 60 cartas."))));

            DeckValidationResponseDto result = service.validateExistingDeck(7L, owner.getId());

            assertThat(result.isValid()).isFalse();
            assertThat(result.getViolations()).hasSize(1);
            assertThat(result.getViolations().get(0).getRule()).isEqualTo(DeckRule.SIZE_60);
        }

        @Test
        @DisplayName("mazo de otro usuario / inexistente → DeckNotFoundException, NO corre validator")
        void notFound() {
            when(deckRepository.findByIdAndUserIdAndDeletedFalse(99L, owner.getId())).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.validateExistingDeck(99L, owner.getId()))
                    .isInstanceOf(DeckNotFoundException.class);

            verify(deckValidator, org.mockito.Mockito.never()).validate(any(DeckComposition.class));
        }
    }

    // ===================================================================
    // helpers
    // ===================================================================

    private static CardEntity card(String id, String name, CardType type) {
        return CardEntity.builder().id(id).name(name).type(type).build();
    }

    private DeckEntity deckEntity(Long id, String name) {
        return DeckEntity.builder()
                .id(id)
                .user(owner)
                .name(name)
                .cards(new ArrayList<>())
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
    }

    private DeckCardEntity deckCard(DeckEntity deck, CardEntity card, int qty) {
        return DeckCardEntity.builder()
                .id(new DeckCardId(deck.getId(), card.getId()))
                .deck(deck)
                .card(card)
                .quantity(qty)
                .build();
    }

    private static DeckRequestDto request(String name, DeckLineRequestDto... lines) {
        return DeckRequestDto.builder().name(name).lines(List.of(lines)).build();
    }

    private static DeckLineRequestDto line(String cardId, int qty) {
        return DeckLineRequestDto.builder().cardId(cardId).quantity(qty).build();
    }
}
