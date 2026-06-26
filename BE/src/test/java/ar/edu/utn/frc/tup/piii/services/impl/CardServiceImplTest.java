package ar.edu.utn.frc.tup.piii.services.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.edu.utn.frc.tup.piii.dtos.common.PageResponse;
import ar.edu.utn.frc.tup.piii.entities.CardEntity;
import ar.edu.utn.frc.tup.piii.engine.model.card.CardType;
import ar.edu.utn.frc.tup.piii.repositories.CardRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.modelmapper.ModelMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class CardServiceImplTest {

    @Mock
    private CardRepository cardRepository;

    @Spy
    private ModelMapper modelMapper = new ModelMapper();

    @Spy
    private ObjectMapper objectMapper = new ObjectMapper();

    @InjectMocks
    private CardServiceImpl service;

    private CardEntity venusaur;

    @BeforeEach
    void setUp() {
        venusaur = CardEntity.builder()
                .id("xy1-1")
                .name("Venusaur-EX")
                .type(CardType.POKEMON_EX)
                .hp(180)
                .setCode("xy1")
                .build();
    }

    @Test
    void findCardsTranslatesApiPageToZeroIndexedAndAppliesFilters() {
        when(cardRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(venusaur), PageRequest.of(0, 20), 1));

        PageResponse<?> response = service.findCards("xy1", CardType.POKEMON_EX, 1, 20);

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(cardRepository).findAll(any(Specification.class), pageableCaptor.capture());
        assertThat(pageableCaptor.getValue().getPageNumber()).isZero(); // API page=1 -> Spring 0
        assertThat(pageableCaptor.getValue().getPageSize()).isEqualTo(20);
        assertThat(response.getPage()).isEqualTo(1);                    // response stays 1-indexed
        assertThat(response.getSize()).isEqualTo(20);
        assertThat(response.getTotal()).isEqualTo(1);
        assertThat(response.getContent()).hasSize(1);
    }

    @Test
    void findCardsClampsInvalidPageAndSize() {
        when(cardRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(Page.empty());

        service.findCards(null, null, 0, 9999);

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(cardRepository).findAll(any(Specification.class), captor.capture());
        assertThat(captor.getValue().getPageNumber()).isZero();   // page<1 clamped to 1, then -1
        assertThat(captor.getValue().getPageSize()).isEqualTo(100); // size capped at MAX
    }

    @Test
    void findCardsFallsBackToDefaultSizeWhenZeroOrNegative() {
        when(cardRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(Page.empty());

        service.findCards(null, null, 1, 0);

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(cardRepository).findAll(any(Specification.class), captor.capture());
        assertThat(captor.getValue().getPageSize()).isEqualTo(20);
    }

    @Test
    void findByIdReturnsMappedDto() {
        when(cardRepository.findById("xy1-1")).thenReturn(Optional.of(venusaur));

        var dto = service.findById("xy1-1");

        assertThat(dto.getId()).isEqualTo("xy1-1");
        assertThat(dto.getName()).isEqualTo("Venusaur-EX");
        assertThat(dto.getType()).isEqualTo(CardType.POKEMON_EX);
    }

    @Test
    void findByIdThrowsNotFoundWhenMissing() {
        when(cardRepository.findById(eq("missing"))).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById("missing"))
                .isInstanceOf(ResponseStatusException.class)
                .extracting(t -> ((ResponseStatusException) t).getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void findByIdParsesAttacksJsonIntoDto() {
        // Mirrors a real persisted blob (PokemonTcgAttackDto -> JSON, with
        // convertedEnergyCost present — must be ignored by AttackResponseDto).
        String json = "[{\"name\":\"Poison Powder\",\"cost\":[\"Grass\",\"Colorless\"],"
                + "\"convertedEnergyCost\":2,\"damage\":\"30\","
                + "\"text\":\"Your opponent's Active Pokemon is now Poisoned.\"},"
                + "{\"name\":\"Solar Beam\",\"cost\":[\"Grass\",\"Grass\",\"Colorless\"],"
                + "\"convertedEnergyCost\":3,\"damage\":\"80\",\"text\":\"\"}]";
        venusaur.setAttacksJson(json);
        when(cardRepository.findById("xy1-1")).thenReturn(Optional.of(venusaur));

        var dto = service.findById("xy1-1");

        assertThat(dto.getAttacks()).hasSize(2);
        assertThat(dto.getAttacks().get(0).getName()).isEqualTo("Poison Powder");
        assertThat(dto.getAttacks().get(0).getCost()).containsExactly("Grass", "Colorless");
        assertThat(dto.getAttacks().get(0).getDamage()).isEqualTo("30");
        assertThat(dto.getAttacks().get(1).getName()).isEqualTo("Solar Beam");
        assertThat(dto.getAttacks().get(1).getCost()).hasSize(3);
    }

    @Test
    void findByIdReturnsEmptyAttacksWhenJsonIsNull() {
        // Trainers and Energies have no attacks_json at all.
        venusaur.setAttacksJson(null);
        when(cardRepository.findById("xy1-1")).thenReturn(Optional.of(venusaur));

        var dto = service.findById("xy1-1");

        assertThat(dto.getAttacks()).isEmpty();
    }

    @Test
    void findByIdReturnsEmptyAttacksWhenJsonIsBlank() {
        venusaur.setAttacksJson("   ");
        when(cardRepository.findById("xy1-1")).thenReturn(Optional.of(venusaur));

        var dto = service.findById("xy1-1");

        assertThat(dto.getAttacks()).isEmpty();
    }

    @Test
    void findByIdThrowsWhenAttacksJsonIsMalformed() {
        venusaur.setAttacksJson("{ not valid json");
        when(cardRepository.findById("xy1-1")).thenReturn(Optional.of(venusaur));

        assertThatThrownBy(() -> service.findById("xy1-1"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Malformed attacks_json");
    }
}
