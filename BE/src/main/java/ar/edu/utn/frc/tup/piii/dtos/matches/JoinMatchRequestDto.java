package ar.edu.utn.frc.tup.piii.dtos.matches;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Request to join an existing match as the second player (Fase 4, #125). The
 * joiner brings one of their decks; the server registers them as
 * {@code Player.TWO} and transitions the match {@code WAITING -> SETUP}.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class JoinMatchRequestDto {

    @NotNull(message = "deckId es obligatorio.")
    private Long deckId;
}
