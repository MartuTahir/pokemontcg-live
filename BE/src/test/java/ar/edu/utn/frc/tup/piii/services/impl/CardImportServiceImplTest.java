package ar.edu.utn.frc.tup.piii.services.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyIterable;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.edu.utn.frc.tup.piii.clients.pokemontcg.PokemonTcgCardMapper;
import ar.edu.utn.frc.tup.piii.clients.pokemontcg.PokemonTcgClient;
import ar.edu.utn.frc.tup.piii.clients.pokemontcg.dto.PokemonTcgCardDto;
import ar.edu.utn.frc.tup.piii.clients.pokemontcg.dto.PokemonTcgSetRefDto;
import ar.edu.utn.frc.tup.piii.dtos.cards.ImportCardsResponseDto;
import ar.edu.utn.frc.tup.piii.engine.model.card.CardType;
import ar.edu.utn.frc.tup.piii.entities.CardEntity;
import ar.edu.utn.frc.tup.piii.repositories.CardRepository;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CardImportServiceImplTest {

    @Mock
    private PokemonTcgClient client;

    @Mock
    private PokemonTcgCardMapper mapper;

    @Mock
    private CardRepository cardRepository;

    @InjectMocks
    private CardImportServiceImpl service;

    private PokemonTcgCardDto dto1;
    private PokemonTcgCardDto dto2;
    private PokemonTcgCardDto dto3;
    private CardEntity entity1;
    private CardEntity entity2;
    private CardEntity entity3;

    @BeforeEach
    void setUp() {
        dto1 = dto("xy1-1");
        dto2 = dto("xy1-2");
        dto3 = dto("xy1-3");
        entity1 = entity("xy1-1");
        entity2 = entity("xy1-2");
        entity3 = entity("xy1-3");
    }

    @Test
    void allCardsNewCountAsImported() {
        when(client.fetchCardsBySet("xy1")).thenReturn(List.of(dto1, dto2, dto3));
        when(cardRepository.findAllById(any())).thenReturn(List.of());
        when(mapper.toEntity(dto1)).thenReturn(entity1);
        when(mapper.toEntity(dto2)).thenReturn(entity2);
        when(mapper.toEntity(dto3)).thenReturn(entity3);

        ImportCardsResponseDto result = service.importSet("xy1");

        assertThat(result.imported()).isEqualTo(3);
        assertThat(result.skipped()).isZero();
        assertThat(result.durationMs()).isGreaterThanOrEqualTo(0);
        verify(cardRepository).saveAll(List.of(entity1, entity2, entity3));
    }

    @Test
    void allCardsExistingCountAsSkipped() {
        when(client.fetchCardsBySet("xy1")).thenReturn(List.of(dto1, dto2, dto3));
        when(cardRepository.findAllById(any())).thenReturn(List.of(entity1, entity2, entity3));
        when(mapper.toEntity(dto1)).thenReturn(entity1);
        when(mapper.toEntity(dto2)).thenReturn(entity2);
        when(mapper.toEntity(dto3)).thenReturn(entity3);

        ImportCardsResponseDto result = service.importSet("xy1");

        assertThat(result.imported()).isZero();
        assertThat(result.skipped()).isEqualTo(3);
    }

    @Test
    void partialOverlapSplitsCountersCorrectly() {
        when(client.fetchCardsBySet("xy1")).thenReturn(List.of(dto1, dto2, dto3));
        // xy1-1 already exists, xy1-2 and xy1-3 are new.
        when(cardRepository.findAllById(any())).thenReturn(List.of(entity1));
        when(mapper.toEntity(dto1)).thenReturn(entity1);
        when(mapper.toEntity(dto2)).thenReturn(entity2);
        when(mapper.toEntity(dto3)).thenReturn(entity3);

        ImportCardsResponseDto result = service.importSet("xy1");

        assertThat(result.imported()).isEqualTo(2);
        assertThat(result.skipped()).isEqualTo(1);
    }

    @Test
    void emptyUpstreamReturnsZeroCountersAndSkipsRepoCalls() {
        when(client.fetchCardsBySet("xy1")).thenReturn(List.of());

        ImportCardsResponseDto result = service.importSet("xy1");

        assertThat(result.imported()).isZero();
        assertThat(result.skipped()).isZero();
        verify(cardRepository, never()).findAllById(any());
        verify(cardRepository, never()).saveAll(anyIterable());
    }

    @Test
    void incomingIdsAreLookedUpInBatch() {
        when(client.fetchCardsBySet("xy1")).thenReturn(List.of(dto1, dto2, dto3));
        when(cardRepository.findAllById(any())).thenReturn(List.of());
        when(mapper.toEntity(any(PokemonTcgCardDto.class))).thenReturn(entity1);

        service.importSet("xy1");

        // Single batch lookup, NOT one findById per card.
        verify(cardRepository).findAllById(Set.of("xy1-1", "xy1-2", "xy1-3"));
    }

    private static PokemonTcgCardDto dto(String id) {
        return new PokemonTcgCardDto(id, "Test", "Pokémon", List.of("Basic"),
                null, "50", List.of("Grass"), null, null, null, null, 1, null,
                new PokemonTcgSetRefDto("xy1"), id.split("-")[1]);
    }

    private static CardEntity entity(String id) {
        return CardEntity.builder()
                .id(id)
                .name("Test")
                .type(CardType.POKEMON_BASICO)
                .setCode("xy1")
                .build();
    }
}
