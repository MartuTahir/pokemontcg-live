package ar.edu.utn.frc.tup.piii.engine.effect;

import static org.assertj.core.api.Assertions.assertThat;

import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.CardType;
import ar.edu.utn.frc.tup.piii.engine.model.card.ElementType;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class DiscardEnergyEffectTest {

    // -----------------------------------------------------------------------
    // Helpers
    // -----------------------------------------------------------------------

    private static Card energy(ElementType type) {
        String name = type.name().charAt(0) + type.name().substring(1).toLowerCase() + " Energy";
        return Card.builder()
                .id(type.name().toLowerCase() + "-energy")
                .name(name)
                .type(CardType.ENERGIA_BASICA)
                .elementType(type)
                .build();
    }

    private static CardInPlay pokemonWith(Card... energies) {
        return CardInPlay.builder()
                .attachedEnergies(new ArrayList<>(List.of(energies)))
                .build();
    }

    /** Context with explicit PlayerState on both sides (needed for discard-pile checks). */
    private static AttackContext context(CardInPlay attacker, CardInPlay defender,
                                         PlayerState attackerSide, PlayerState defenderSide) {
        return AttackContext.builder()
                .attacker(attacker)
                .defender(defender)
                .attackerSide(attackerSide)
                .defenderSide(defenderSide)
                .selectedTargets(List.of())
                .build();
    }

    /** Convenience: only attacker + attackerSide matter (tests 1-5, 9). */
    private static AttackContext attackerContext(CardInPlay attacker, PlayerState attackerSide) {
        return context(attacker, CardInPlay.builder().build(), attackerSide, PlayerState.builder().build());
    }

    // -----------------------------------------------------------------------
    // Amount-mode edge cases
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("target_with_zero_energies_isNoOp: attached=[], amount=2 → no cards removed, discard pile empty")
    void target_with_zero_energies_isNoOp() {
        CardInPlay pokemon = pokemonWith();
        PlayerState side = PlayerState.builder().build();
        AttackContext ctx = attackerContext(pokemon, side);

        new DiscardEnergyEffect(Target.ATTACKER, DiscardMode.AMOUNT, 2, null)
                .applyPostDamage(ctx);

        assertThat(pokemon.getAttachedEnergies()).isEmpty();
        assertThat(side.getDiscardPile()).isEmpty();
    }

    @Test
    @DisplayName("target_with_less_than_amount_discardsAvailable: attached=[Fire,Fire], amount=3 → discards 2, no exception")
    void target_with_less_than_amount_discardsAvailable() {
        Card fire1 = energy(ElementType.FIRE);
        Card fire2 = energy(ElementType.FIRE);
        CardInPlay pokemon = pokemonWith(fire1, fire2);
        PlayerState side = PlayerState.builder().build();
        AttackContext ctx = attackerContext(pokemon, side);

        new DiscardEnergyEffect(Target.ATTACKER, DiscardMode.AMOUNT, 3, null)
                .applyPostDamage(ctx);

        assertThat(pokemon.getAttachedEnergies()).isEmpty();
        assertThat(side.getDiscardPile()).containsExactly(fire1, fire2);
    }

    @Test
    @DisplayName("target_with_exact_amount_discardsAll: attached=[Fire,Fire], amount=2 → discards 2")
    void target_with_exact_amount_discardsAll() {
        Card fire1 = energy(ElementType.FIRE);
        Card fire2 = energy(ElementType.FIRE);
        CardInPlay pokemon = pokemonWith(fire1, fire2);
        PlayerState side = PlayerState.builder().build();
        AttackContext ctx = attackerContext(pokemon, side);

        new DiscardEnergyEffect(Target.ATTACKER, DiscardMode.AMOUNT, 2, null)
                .applyPostDamage(ctx);

        assertThat(pokemon.getAttachedEnergies()).isEmpty();
        assertThat(side.getDiscardPile()).hasSize(2);
    }

    @Test
    @DisplayName("target_with_more_than_amount_discardsFirstN: attached=[Fire,Water,Fire,Fire], amount=2 → first 2 discarded in encounter order")
    void target_with_more_than_amount_discardsFirstN() {
        Card fire = energy(ElementType.FIRE);
        Card water = energy(ElementType.WATER);
        Card fire2 = energy(ElementType.FIRE);
        Card fire3 = energy(ElementType.FIRE);
        CardInPlay pokemon = pokemonWith(fire, water, fire2, fire3);
        PlayerState side = PlayerState.builder().build();
        AttackContext ctx = attackerContext(pokemon, side);

        new DiscardEnergyEffect(Target.ATTACKER, DiscardMode.AMOUNT, 2, null)
                .applyPostDamage(ctx);

        // First two in encounter order discarded
        assertThat(side.getDiscardPile()).containsExactly(fire, water);
        // Last two remain attached
        assertThat(pokemon.getAttachedEnergies()).containsExactly(fire2, fire3);
    }

    // -----------------------------------------------------------------------
    // ALL mode
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("mode_ALL_discardsAllRegardlessOfAmount: amount=999 is ignored, all 3 discarded")
    void mode_ALL_discardsAllRegardlessOfAmount() {
        Card fire = energy(ElementType.FIRE);
        Card water = energy(ElementType.WATER);
        Card lightning = energy(ElementType.LIGHTNING);
        CardInPlay pokemon = pokemonWith(fire, water, lightning);
        PlayerState side = PlayerState.builder().build();
        AttackContext ctx = attackerContext(pokemon, side);

        new DiscardEnergyEffect(Target.ATTACKER, DiscardMode.ALL, 999, null)
                .applyPostDamage(ctx);

        assertThat(pokemon.getAttachedEnergies()).isEmpty();
        assertThat(side.getDiscardPile()).containsExactly(fire, water, lightning);
    }

    @Test
    @DisplayName("mode_ALL_withType_discardsAllOfType: attached=[Fire,Water,Fire,Lightning], type=FIRE → 2 Fires removed")
    void mode_ALL_withType_discardsAllOfType() {
        Card fire1 = energy(ElementType.FIRE);
        Card water = energy(ElementType.WATER);
        Card fire2 = energy(ElementType.FIRE);
        Card lightning = energy(ElementType.LIGHTNING);
        CardInPlay pokemon = pokemonWith(fire1, water, fire2, lightning);
        PlayerState side = PlayerState.builder().build();
        AttackContext ctx = attackerContext(pokemon, side);

        new DiscardEnergyEffect(Target.ATTACKER, DiscardMode.ALL, 0, ElementType.FIRE)
                .applyPostDamage(ctx);

        assertThat(pokemon.getAttachedEnergies()).containsExactly(water, lightning);
        assertThat(side.getDiscardPile()).containsExactly(fire1, fire2);
    }

    // -----------------------------------------------------------------------
    // Type filtering in AMOUNT mode
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("mode_AMOUNT_withType_skipsNonMatching: attached=[Water,Fire,Water,Fire], amount=1, type=FIRE → first Fire discarded, others stay")
    void mode_AMOUNT_withType_skipsNonMatching() {
        Card water1 = energy(ElementType.WATER);
        Card fire1 = energy(ElementType.FIRE);
        Card water2 = energy(ElementType.WATER);
        Card fire2 = energy(ElementType.FIRE);
        CardInPlay pokemon = pokemonWith(water1, fire1, water2, fire2);
        PlayerState side = PlayerState.builder().build();
        AttackContext ctx = attackerContext(pokemon, side);

        new DiscardEnergyEffect(Target.ATTACKER, DiscardMode.AMOUNT, 1, ElementType.FIRE)
                .applyPostDamage(ctx);

        assertThat(side.getDiscardPile()).containsExactly(fire1);
        assertThat(pokemon.getAttachedEnergies()).containsExactly(water1, water2, fire2);
    }

    // -----------------------------------------------------------------------
    // Target routing — correct PlayerState receives the cards
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("target_DEFENDER_movesToDefenderOwnerDiscardPile: only defender's discard pile grows")
    void target_DEFENDER_movesToDefenderOwnerDiscardPile() {
        Card darkness = energy(ElementType.DARKNESS);
        CardInPlay attacker = pokemonWith();
        CardInPlay defender = pokemonWith(darkness);
        PlayerState attackerSide = PlayerState.builder().build();
        PlayerState defenderSide = PlayerState.builder().build();
        AttackContext ctx = context(attacker, defender, attackerSide, defenderSide);

        new DiscardEnergyEffect(Target.DEFENDER, DiscardMode.AMOUNT, 1, null)
                .applyPostDamage(ctx);

        assertThat(defenderSide.getDiscardPile()).containsExactly(darkness);
        assertThat(attackerSide.getDiscardPile()).isEmpty();
        assertThat(defender.getAttachedEnergies()).isEmpty();
        assertThat(attacker.getAttachedEnergies()).isEmpty();
    }

    @Test
    @DisplayName("target_ATTACKER_movesToAttackerOwnerDiscardPile: only attacker's discard pile grows")
    void target_ATTACKER_movesToAttackerOwnerDiscardPile() {
        Card fire = energy(ElementType.FIRE);
        CardInPlay attacker = pokemonWith(fire);
        CardInPlay defender = pokemonWith();
        PlayerState attackerSide = PlayerState.builder().build();
        PlayerState defenderSide = PlayerState.builder().build();
        AttackContext ctx = context(attacker, defender, attackerSide, defenderSide);

        new DiscardEnergyEffect(Target.ATTACKER, DiscardMode.ALL, 0, null)
                .applyPostDamage(ctx);

        assertThat(attackerSide.getDiscardPile()).containsExactly(fire);
        assertThat(defenderSide.getDiscardPile()).isEmpty();
        assertThat(attacker.getAttachedEnergies()).isEmpty();
        assertThat(defender.getAttachedEnergies()).isEmpty();
    }

    // -----------------------------------------------------------------------
    // Unused hooks must be no-op
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("otherHooks_areNoOp: applySelections and applyCancelModifiers do nothing")
    void otherHooks_areNoOp() {
        Card fire = energy(ElementType.FIRE);
        CardInPlay pokemon = pokemonWith(fire);
        PlayerState side = PlayerState.builder().build();
        AttackContext ctx = attackerContext(pokemon, side);

        DiscardEnergyEffect effect =
                new DiscardEnergyEffect(Target.ATTACKER, DiscardMode.ALL, 0, null);
        effect.applySelections(ctx);
        effect.applyCancelModifiers(ctx);

        // Only applyPostDamage would trigger a discard — hooks must not
        assertThat(pokemon.getAttachedEnergies()).containsExactly(fire);
        assertThat(side.getDiscardPile()).isEmpty();
    }
}
