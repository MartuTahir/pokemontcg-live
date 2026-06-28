package ar.edu.utn.frc.tup.piii.engine.validation;

import ar.edu.utn.frc.tup.piii.engine.action.DeckSearchResultAction;
import ar.edu.utn.frc.tup.piii.engine.action.TargetRef;
import ar.edu.utn.frc.tup.piii.engine.action.ValidationResult;
import ar.edu.utn.frc.tup.piii.engine.effect.DeckSearchSpec;
import ar.edu.utn.frc.tup.piii.engine.effect.SearchDestination;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import java.util.ArrayList;
import java.util.List;

/**
 * Validates a {@link DeckSearchResultAction} against the pending
 * {@link DeckSearchSpec} (#464 Cat. B).
 *
 * <p>Checks performed (resource/board layer only — phase and ownership are
 * handled by {@link DefaultRuleValidator}'s turn/phase layer):</p>
 * <ol>
 *   <li>The pending deck-search spec is non-null (engine is in the right state).</li>
 *   <li>{@code selectedCardIds.size() ≤ spec.maxCount()}.</li>
 *   <li>Every selected card ID exists in the actor's deck pile.</li>
 *   <li>Every selected card matches {@code spec.filter()}.</li>
 *   <li>For {@link SearchDestination#BENCH}: the actor has enough bench capacity.</li>
 *   <li>For {@link SearchDestination#ATTACH_TO_ANY}: {@code attachTargets} is
 *       the same size as {@code selectedCardIds} and every target references a
 *       non-null Pokémon slot owned by the actor.</li>
 * </ol>
 */
final class DeckSearchRuleValidator implements ActionRuleValidator<DeckSearchResultAction> {

    @Override
    public ValidationResult validate(GameState state, DeckSearchResultAction action) {
        DeckSearchSpec spec = state.getPendingDeckSearch();
        if (spec == null) {
            return ValidationResult.invalid(
                    "No hay búsqueda de mazo pendiente en este momento.");
        }
        List<String> ids = action.selectedCardIds();
        if (ids.size() > spec.maxCount()) {
            return ValidationResult.invalid(
                    "Elegiste más cartas de las permitidas: máximo " + spec.maxCount() + ".");
        }
        PlayerState ps = ValidatorSupport.playerStateOf(state, action.actor());
        if (ps == null) {
            return ValidationResult.invalid("No se encontró el tablero del jugador.");
        }
        List<Card> deck = new ArrayList<>(ps.getDeckPile());
        List<Card> resolved = new ArrayList<>();
        for (String id : ids) {
            Card found = deck.stream()
                    .filter(c -> id.equals(c.getId()))
                    .findFirst()
                    .orElse(null);
            if (found == null) {
                return ValidationResult.invalid(
                        "La carta '" + id + "' no está en tu mazo.");
            }
            if (!spec.filter().matches(found)) {
                return ValidationResult.invalid(
                        "La carta '" + found.getName() + "' no cumple el filtro de búsqueda.");
            }
            // Remove from working copy so duplicates aren't picked twice.
            deck.remove(found);
            resolved.add(found);
        }
        return switch (spec.destination()) {
            case BENCH -> validateBenchCapacity(ps, resolved.size());
            case ATTACH_TO_ANY -> validateAttachTargets(state, action, resolved.size());
            case HAND -> ValidationResult.ok();
            // EVOLVE_FROM_DECK (#505): validator confirms exactly 1 card selected matching the filter.
            // Target slot existence and evolution logic are handled by resolveDeckSearch().
            case EVOLVE_FROM_DECK -> ValidationResult.ok();
        };
    }

    private static ValidationResult validateBenchCapacity(PlayerState ps, int count) {
        long emptySlots = ps.getBench().stream().filter(slot -> slot == null).count();
        int totalCapacity = (int) (emptySlots + (5 - ps.getBench().size()));
        if (totalCapacity < count) {
            return ValidationResult.invalid(
                    "No hay espacio suficiente en tu banca para poner " + count + " Pokémon.");
        }
        return ValidationResult.ok();
    }

    private static ValidationResult validateAttachTargets(
            GameState state, DeckSearchResultAction action, int cardCount) {
        List<TargetRef> targets = action.attachTargets();
        if (targets.size() != cardCount) {
            return ValidationResult.invalid(
                    "Debés indicar un destino de adjuntamiento por cada energía seleccionada.");
        }
        PlayerState ps = ValidatorSupport.playerStateOf(state, action.actor());
        for (TargetRef target : targets) {
            if (target.owner() != action.actor()) {
                return ValidationResult.invalid(
                        "Solo podés adjuntar energías a tus propios Pokémon.");
            }
            if (ValidatorSupport.resolveTarget(ps, target.position()) == null) {
                return ValidationResult.invalid(
                        "El slot destino de adjuntamiento no tiene un Pokémon.");
            }
        }
        return ValidationResult.ok();
    }
}
