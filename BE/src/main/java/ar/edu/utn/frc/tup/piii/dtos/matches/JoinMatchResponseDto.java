package ar.edu.utn.frc.tup.piii.dtos.matches;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Response of {@code POST /api/v1/matches/{id}/join}: the id of the match the
 * player joined, which is now in {@code SETUP}. The client uses it to navigate
 * to the match's setup screen.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class JoinMatchResponseDto {

    private Long matchId;
}
