package ar.edu.utn.frc.tup.piii.engine.damage;

import ar.edu.utn.frc.tup.piii.engine.action.ValidationResult;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Attack;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.ElementType;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Default {@link EnergyCostValidator} (RF-01c step 1).
 *
 * <p>Algorithm: split the attack cost into typed requirements and a colorless
 * count. Each typed requirement must be paid by an attached energy of that
 * exact element; the colorless requirement is then paid by ANY remaining
 * energy (a leftover typed energy can pay colorless, but never the reverse).</p>
 */
public class DefaultEnergyCostValidator implements EnergyCostValidator {

    private static final ElementType COLORLESS = ElementType.COLORLESS;

    @Override
    public ValidationResult validate(CardInPlay attacker, Attack attack) {
        List<ElementType> cost = (attack == null) ? null : attack.getEnergyCost();
        if (cost == null || cost.isEmpty()) {
            return ValidationResult.ok(); // effect-only / no-cost attack
        }

        Map<ElementType, Integer> required = new EnumMap<>(ElementType.class);
        int colorless = 0;
        for (ElementType symbol : cost) {
            if (symbol == COLORLESS) {
                colorless++;
            } else {
                required.merge(symbol, 1, Integer::sum);
            }
        }

        Map<ElementType, Integer> available = countAvailableByElement(attacker);
        int totalAvailable = totalEnergies(attacker);

        // Typed requirements must be paid by matching energy.
        List<String> shortfalls = new ArrayList<>();
        int totalMissing = 0;
        int typedRequired = 0;
        for (Map.Entry<ElementType, Integer> entry : required.entrySet()) {
            int need = entry.getValue();
            typedRequired += need;
            int have = available.getOrDefault(entry.getKey(), 0);
            if (have < need) {
                int missing = need - have;
                totalMissing += missing;
                shortfalls.add(energyPhrase(missing, entry.getKey().getDisplayName()));
            }
        }
        if (!shortfalls.isEmpty()) {
            return ValidationResult.invalid(buildMessage(totalMissing, shortfalls));
        }

        // Colorless is paid by any energy left after covering the typed cost.
        int remaining = totalAvailable - typedRequired;
        if (remaining < colorless) {
            int missing = colorless - remaining;
            return ValidationResult.invalid(
                    buildMessage(missing, List.of(energyPhrase(missing, COLORLESS.getDisplayName()))));
        }

        return ValidationResult.ok();
    }

    private static Map<ElementType, Integer> countAvailableByElement(CardInPlay attacker) {
        Map<ElementType, Integer> available = new EnumMap<>(ElementType.class);
        for (Card energy : energies(attacker)) {
            ElementType element = energy.getElementType();
            if (element != null) {
                available.merge(element, 1, Integer::sum);
            }
        }
        return available;
    }

    private static int totalEnergies(CardInPlay attacker) {
        return energies(attacker).size();
    }

    private static List<Card> energies(CardInPlay attacker) {
        if (attacker == null || attacker.getAttachedEnergies() == null) {
            return List.of();
        }
        return attacker.getAttachedEnergies();
    }

    private static String buildMessage(int totalMissing, List<String> shortfalls) {
        String verb = (totalMissing == 1) ? "te falta" : "te faltan";
        return "No puedes atacar: " + verb + " " + String.join(" y ", shortfalls)
                + " para este ataque.";
    }

    private static String energyPhrase(int count, String elementName) {
        String noun = (count == 1) ? "Energía" : "Energías";
        return count + " " + noun + " de " + elementName;
    }
}
