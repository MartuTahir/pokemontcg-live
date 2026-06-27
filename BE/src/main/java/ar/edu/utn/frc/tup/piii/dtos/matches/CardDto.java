package ar.edu.utn.frc.tup.piii.dtos.matches;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Transport view of an engine {@code Card} definition. Enums travel as their
 * names so the contract stays decoupled from the engine's domain types.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CardDto {

    private String id;
    private String name;
    private String type;
    private String elementType;
    private Integer hp;
    private String weaknessType;
    private String resistanceType;
    private Integer retreatCost;
    private String evolvesFrom;
    private String imageUrl;
    private String imageUrlEs;
    private List<AttackDto> attacks;
    private List<AbilityDto> abilities;
}
