package ar.edu.utn.frc.tup.piii.engine.validation;

import ar.edu.utn.frc.tup.piii.engine.action.PlaceBasicAction;
import ar.edu.utn.frc.tup.piii.engine.action.ValidationResult;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.CardType;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import java.util.Objects;

/**
 * RF-01a/RF-01b: only Basic Pokémon may be placed, and only while the Bench has
 * room ({@value #BENCH_MAX_SIZE} max).
 */
final class PlaceBasicRuleValidator implements ActionRuleValidator<PlaceBasicAction> {

    /** Maximum number of Pokémon a player may have benched at once (RF-01a). */
    private static final int BENCH_MAX_SIZE = 5;

    @Override
    public ValidationResult validate(GameState state, PlaceBasicAction action) {
        if (action.card() == null || !isBasicPokemon(action.card().getType())) {
            return ValidationResult.invalid("Solo podés colocar Pokémon Básicos en la Banca.");
        }
        int idx = action.benchIndex();
        if (idx < 0 || idx >= BENCH_MAX_SIZE) {
            return ValidationResult.invalid(
                    "benchIndex debe estar entre 0 y " + (BENCH_MAX_SIZE - 1) + ".");
        }
        PlayerState ps = ValidatorSupport.playerStateOf(state, action.actor());
        long occupied = ps.getBench().stream().filter(Objects::nonNull).count();
        if (occupied >= BENCH_MAX_SIZE) {
            return ValidationResult.invalid(
                    "No queda lugar en tu Banca: ya tenés " + BENCH_MAX_SIZE + " Pokémon allí.");
        }
        CardInPlay existing = idx < ps.getBench().size() ? ps.getBench().get(idx) : null;
        if (existing != null) {
            return ValidationResult.invalid("El slot " + idx + " de la Banca ya está ocupado.");
        }
        return ValidationResult.ok();
    }

    private static boolean isBasicPokemon(CardType type) {
        return type == CardType.POKEMON_BASICO || type == CardType.POKEMON_EX;
    }
}
