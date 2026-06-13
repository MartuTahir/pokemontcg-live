package ar.edu.utn.frc.tup.piii.dtos.matches;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Request to create a new match (RF — matchmaking). The creator brings one of
 * their decks; the server registers them as {@code Player.ONE} and leaves the
 * match in {@code WAITING} until a second player joins.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateMatchRequestDto {

    @NotNull(message = "deckId es obligatorio.")
    private Long deckId;
}
