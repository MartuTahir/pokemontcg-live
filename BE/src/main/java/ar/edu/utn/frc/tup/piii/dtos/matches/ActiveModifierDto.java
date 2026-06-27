package ar.edu.utn.frc.tup.piii.dtos.matches;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ActiveModifierDto {
    private String type;
    private String owner;
    private int turnsRemaining;
    private Integer amount;
    private String attackName;
}
