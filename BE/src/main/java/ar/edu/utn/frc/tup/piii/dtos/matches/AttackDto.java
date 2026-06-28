package ar.edu.utn.frc.tup.piii.dtos.matches;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Public wire view of an attack printed on a card inside a match snapshot.
 *
 * <p>This shape follows the engine's already-normalized attack model instead
 * of the pokemontcg.io payload, so match clients can render attack buttons and
 * estimate energy availability without knowing upstream field names.</p>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AttackDto {

    private String name;
    private String nameEs;
    private Integer baseDamage;
    private List<String> energyCost;
    private String effectText;
}
