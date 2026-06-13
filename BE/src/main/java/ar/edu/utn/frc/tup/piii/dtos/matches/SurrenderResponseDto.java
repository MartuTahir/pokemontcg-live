package ar.edu.utn.frc.tup.piii.dtos.matches;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Confirmation of a surrender ({@code POST /matches/{id}/surrender}): the match
 * is now FINISHED with the opponent as winner and {@code SURRENDER} as the end
 * reason.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SurrenderResponseDto {

    private Long matchId;
    private String state;
    private int winner;
    private String endReason;
}
