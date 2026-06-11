package ar.edu.utn.frc.tup.piii.controllers;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ar.edu.utn.frc.tup.piii.dtos.cards.CardResponseDto;
import ar.edu.utn.frc.tup.piii.dtos.common.PageResponse;
import ar.edu.utn.frc.tup.piii.engine.model.card.CardType;
import ar.edu.utn.frc.tup.piii.services.CardService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

@WebMvcTest(CardController.class)
@AutoConfigureMockMvc(addFilters = false)
class CardControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private CardService cardService;

    private CardResponseDto sampleDto() {
        return CardResponseDto.builder()
                .id("xy1-1")
                .name("Venusaur-EX")
                .type(CardType.POKEMON_EX)
                .hp(180)
                .setCode("xy1")
                .build();
    }

    @Test
    void listCardsReturnsPagedJsonWithContractShape() throws Exception {
        PageResponse<CardResponseDto> page = PageResponse.<CardResponseDto>builder()
                .content(List.of(sampleDto()))
                .total(1)
                .page(1)
                .size(20)
                .build();
        when(cardService.findCards(any(), any(), anyInt(), anyInt())).thenReturn(page);

        mockMvc.perform(get("/api/v1/cards").param("set", "xy1").param("type", "POKEMON_EX"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value("xy1-1"))
                .andExpect(jsonPath("$.content[0].name").value("Venusaur-EX"))
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.size").value(20));

        verify(cardService).findCards(eq("xy1"), eq(CardType.POKEMON_EX), eq(1), eq(20));
    }

    @Test
    void listCardsAppliesDefaultPaginationWhenParamsAbsent() throws Exception {
        when(cardService.findCards(any(), any(), anyInt(), anyInt()))
                .thenReturn(PageResponse.<CardResponseDto>builder()
                        .content(List.of()).total(0).page(1).size(20).build());

        mockMvc.perform(get("/api/v1/cards")).andExpect(status().isOk());

        verify(cardService).findCards(eq(null), eq(null), eq(1), eq(20));
    }

    @Test
    void getCardReturnsTheCardWhenItExists() throws Exception {
        when(cardService.findById("xy1-1")).thenReturn(sampleDto());

        mockMvc.perform(get("/api/v1/cards/xy1-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("xy1-1"))
                .andExpect(jsonPath("$.type").value("POKEMON_EX"));
    }

    @Test
    void getCardReturns404WhenMissing() throws Exception {
        when(cardService.findById(anyString()))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Card not found: missing"));

        mockMvc.perform(get("/api/v1/cards/missing")).andExpect(status().isNotFound());
    }
}
