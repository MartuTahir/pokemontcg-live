package ar.edu.utn.frc.tup.piii.engine.model.board;

import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.status.StatusCondition;
import ar.edu.utn.frc.tup.piii.engine.modifier.ActiveModifier;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Runtime instance of a Pokémon card on the board, carrying mutable game state.
 *
 * <p>Counterpart of the immutable {@link Card} definition (docs/product.md:
 * {@code CardInPlay}). A Pokémon is Knocked Out when
 * {@code damageCounters * 10 >= card.hp} (RF-01d).</p>
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CardInPlay {

    /** The immutable card definition this instance is based on. */
    private Card card;

    /** Damage counters placed on the Pokémon; each counter equals 10 HP (RF-01c/RF-01d). */
    private int damageCounters;

    /** Basic/Special Energy cards attached to this Pokémon. */
    @Builder.Default
    private List<Card> attachedEnergies = new ArrayList<>();

    /** Tool card equipped to this Pokémon, if any (max 1 per Pokémon, RF-02). */
    private Card attachedTool;

    /** Active special conditions on this Pokémon (RF-01e compatibility rules apply). */
    @Builder.Default
    private List<StatusCondition> conditions = new ArrayList<>();

    /** Active modifiers on this Pokémon. */
    @Builder.Default
    private List<ActiveModifier> activeModifiers = new ArrayList<>();

    /**
     * True from the moment this Pokémon enters play until the start of its
     * owner's next turn. The evolution rule (RF-01b) blocks evolving a Pokémon
     * the same turn it entered play. The {@code TurnManager} (future issue) is
     * responsible for flipping this back to {@code false} at the start of the
     * owner's next turn; the {@code RuleValidator} only reads it.
     */
    private boolean enteredPlayThisTurn;

    /** Ability names this Pokemon has used during its owner's current turn. */
    @Builder.Default
    private Set<String> abilitiesUsedThisTurn = new HashSet<>();

    public Set<String> getAbilitiesUsedThisTurn() {
        if (abilitiesUsedThisTurn == null) {
            abilitiesUsedThisTurn = new HashSet<>();
        }
        return abilitiesUsedThisTurn;
    }

    public void addModifier(ActiveModifier modifier) {
        if (activeModifiers == null) {
            activeModifiers = new ArrayList<>();
        }
        activeModifiers.add(modifier);
    }

    public void removeExpired() {
        if (activeModifiers != null) {
            activeModifiers.removeIf(m -> m.turnsRemaining() <= 0);
        }
    }

    public boolean hasModifierOfType(Class<? extends ActiveModifier> type) {
        if (activeModifiers == null) {
            return false;
        }
        return activeModifiers.stream().anyMatch(type::isInstance);
    }

    @SuppressWarnings("unchecked")
    public <T extends ActiveModifier> Optional<T> findModifier(Class<T> type) {
        if (activeModifiers == null) {
            return Optional.empty();
        }
        return activeModifiers.stream()
                .filter(type::isInstance)
                .map(m -> (T) m)
                .findFirst();
    }
}

