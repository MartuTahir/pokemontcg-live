package ar.edu.utn.frc.tup.piii.match.snapshot;

import ar.edu.utn.frc.tup.piii.engine.model.status.StatusCondition;
import java.util.ArrayList;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Jackson-friendly projection of a {@code CardInPlay} for a match snapshot.
 *
 * <p>Cards are stored as ids only — the immutable {@code Card} Flyweight cannot
 * be deserialized directly (no default constructor) and is rehydrated through
 * {@code CardRegistry} on reconstruction. This keeps the engine domain free of
 * Jackson annotations (ArchUnit isolation).</p>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CardInPlaySnapshot {

    private String cardId;
    private int damageCounters;
    private List<String> attachedEnergyIds;
    private String attachedToolId;
    private List<StatusCondition> conditions;
    private boolean enteredPlayThisTurn;

    @Builder.Default
    private List<String> abilitiesUsedThisTurn = new ArrayList<>();

    @Builder.Default
    private List<ActiveModifierSnapshot> activeModifiers = new ArrayList<>();
}

