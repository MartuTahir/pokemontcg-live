package ar.edu.utn.frc.tup.piii.dtos.matches;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Prize-card progress for a player: how many have been taken and how many
 * remain face-down (RF-01f). Both players see both counts.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PrizesDto {

    private int taken;
    private int remaining;
}
