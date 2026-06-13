package ar.edu.utn.frc.tup.piii.dtos.matches;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Response of {@code POST /api/v1/matches}: the id of the freshly created match,
 * which the client uses to navigate to its waiting room.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MatchCreatedResponseDto {

    private Long matchId;
}
