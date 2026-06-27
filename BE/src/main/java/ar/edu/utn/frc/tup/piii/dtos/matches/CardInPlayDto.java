package ar.edu.utn.frc.tup.piii.dtos.matches;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Transport view of a Pokémon in play, with its mutable board state (damage,
 * attached energies/tool, special conditions). Visible to both players — board
 * Pokémon are public information (RF-05).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CardInPlayDto {

    private CardDto card;
    private int damageCounters;
    private List<CardDto> attachedEnergies;
    private CardDto attachedTool;
    private List<String> conditions;
    private boolean enteredPlayThisTurn;
    private List<ActiveModifierDto> activeModifiers;
}
