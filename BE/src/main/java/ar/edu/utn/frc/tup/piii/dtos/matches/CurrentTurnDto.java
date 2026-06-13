package ar.edu.utn.frc.tup.piii.dtos.matches;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Whose turn it is and where in the turn cycle the match is (RF-01b).
 * {@code player} is the slot number (1 or 2); {@code phase} is the
 * {@code TurnPhase} name.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CurrentTurnDto {

    private int player;
    private String phase;
    private int turnNumber;
}
