package ar.edu.utn.frc.tup.piii.dtos.matches;

import java.util.ArrayList;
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

    /**
     * Ability names used by this Pokémon during the current turn (populated by #504).
     *
     * <p>{@code @Builder.Default} ensures the builder path always yields an empty mutable
     * list (spec S4); {@code ArrayList} (not {@code List.of()}) because #504 will append
     * to it per turn (design D10). The all-args constructor also receives an explicit
     * {@code new ArrayList<>()} from {@code MatchStateDtoMapper.toCardInPlayDto()} for
     * belt-and-braces safety against Lombok {@code @Builder.Default} edge cases.</p>
     */
    @Builder.Default
    private List<String> abilitiesUsedThisTurn = new ArrayList<>();
}
