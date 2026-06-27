package ar.edu.utn.frc.tup.piii.engine.damage;

import static org.assertj.core.api.Assertions.assertThat;

import ar.edu.utn.frc.tup.piii.engine.damage.handler.AttackPrerequisitesHandler;
import ar.edu.utn.frc.tup.piii.engine.damage.handler.AttackerSelectionsHandler;
import ar.edu.utn.frc.tup.piii.engine.damage.handler.CalculateDamageHandler;
import ar.edu.utn.frc.tup.piii.engine.damage.handler.CancelModifiersHandler;
import ar.edu.utn.frc.tup.piii.engine.damage.handler.ConfusionCheckHandler;
import ar.edu.utn.frc.tup.piii.engine.damage.handler.PostDamageEffectsHandler;
import ar.edu.utn.frc.tup.piii.engine.damage.handler.ValidateEnergyHandler;
import ar.edu.utn.frc.tup.piii.engine.effect.AttackEffectRegistry;
import ar.edu.utn.frc.tup.piii.engine.effect.ability.passive.PassiveAbilityRegistry;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Attack;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.ElementType;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import ar.edu.utn.frc.tup.piii.engine.status.CoinFlipper;
import ar.edu.utn.frc.tup.piii.engine.status.DefaultStatusEffectManager;
import ar.edu.utn.frc.tup.piii.engine.status.StatusEffectManager;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;


/**
 * End-to-end RF-01c walkthrough wiring every handler in order. Mirrors the
 * worked example in {@code docs/game-rules.md} (Charizard Fire Spin vs
 * Squirtle): {@code 100 × 2 weakness − 0 resistance = 200} HP of damage, i.e.
 * 20 damage counters — enough to KO a 60 HP Squirtle.
 *
 * <p>Also pins the abort path end-to-end: when step 1 fails because the
 * energy cost is not paid, the chain short-circuits and the calculator
 * returns 0.</p>
 */
class DefaultAttackPipelineIntegrationTest {

    /** Always heads: the Charizard scenario doesn't carry CONFUNDIDO, so the
     *  flipper is never consulted; the value only matters as a default. */
    private static final CoinFlipper ALWAYS_HEADS = () -> true;
    private static final StatusEffectManager STATUS_EFFECTS =
            new DefaultStatusEffectManager(ALWAYS_HEADS);

    /** Fire Spin has no effect text, so an empty catalog is the real scenario:
     *  steps 3, 5 and 7 resolve to NoEffect and pass through. */
    private static final AttackEffectRegistry NO_EFFECTS =
            new AttackEffectRegistry(Map.of());

    private static final List<AttackHandler> FULL_CHAIN = List.of(
            new ValidateEnergyHandler(),
            new ConfusionCheckHandler(ALWAYS_HEADS),
            new AttackerSelectionsHandler(NO_EFFECTS),
            new AttackPrerequisitesHandler(STATUS_EFFECTS),
            new CancelModifiersHandler(NO_EFFECTS),
            new CalculateDamageHandler(new PassiveAbilityRegistry(Map.of())),
            new PostDamageEffectsHandler(NO_EFFECTS));

    @Test
    void charizardFireSpinKnocksOutSquirtle_endToEnd() {
        Attack fireSpin = Attack.builder()
                .name("Fire Spin")
                .baseDamage(100)
                .energyCost(List.of(
                        ElementType.FIRE, ElementType.FIRE,
                        ElementType.FIRE, ElementType.FIRE))
                .build();

        CardInPlay charizard = pokemonInPlay(
                /* type */ ElementType.FIRE,
                /* weakness */ ElementType.WATER,
                /* resistance */ null,
                /* attachedEnergies */ List.of(
                        ElementType.FIRE, ElementType.FIRE, ElementType.FIRE, ElementType.FIRE));

        CardInPlay squirtle = pokemonInPlay(
                /* type */ ElementType.WATER,
                /* weakness */ ElementType.FIRE,
                /* resistance */ null,
                /* attachedEnergies */ List.of());

        GameState state = duel(Player.ONE, charizard, squirtle);
        DamageCalculator calculator =
                new DefaultDamageCalculator(new DefaultAttackPipeline(FULL_CHAIN));

        int damage = calculator.compute(state, fireSpin);

        assertThat(damage)
                .as("Fire Spin (100) × Squirtle weakness ×2 = 200 HP = 20 damage counters")
                .isEqualTo(200);
        assertThat(damage / 10)
                .as("Damage counters placed on Squirtle (RF-01c paso 6)")
                .isEqualTo(20);
        // 60 HP Squirtle, 200 damage dealt → 200 ≥ 60 means KO (RF-01d).
        assertThat(damage).isGreaterThanOrEqualTo(60);
    }

    @Test
    void attackWithoutEnergyAbortsAtStepOneAndDealsZero_endToEnd() {
        Attack fireSpin = Attack.builder()
                .name("Fire Spin")
                .baseDamage(100)
                .energyCost(List.of(
                        ElementType.FIRE, ElementType.FIRE,
                        ElementType.FIRE, ElementType.FIRE))
                .build();

        CardInPlay charizard = pokemonInPlay(
                ElementType.FIRE, ElementType.WATER, null,
                /* no energies attached */ List.of());
        CardInPlay squirtle = pokemonInPlay(
                ElementType.WATER, ElementType.FIRE, null, List.of());

        GameState state = duel(Player.ONE, charizard, squirtle);
        DamageCalculator calculator =
                new DefaultDamageCalculator(new DefaultAttackPipeline(FULL_CHAIN));

        int damage = calculator.compute(state, fireSpin);

        assertThat(damage).isZero();
    }

    // --- helpers ------------------------------------------------------------

    private static CardInPlay pokemonInPlay(
            ElementType type,
            ElementType weakness,
            ElementType resistance,
            List<ElementType> attachedEnergies) {
        Card card = Card.builder()
                .elementType(type)
                .weaknessType(weakness)
                .resistanceType(resistance)
                .build();
        List<Card> energies = new ArrayList<>();
        for (ElementType element : attachedEnergies) {
            energies.add(Card.builder().elementType(element).build());
        }
        return CardInPlay.builder().card(card).attachedEnergies(energies).build();
    }

    private static GameState duel(Player current, CardInPlay oneActive, CardInPlay twoActive) {
        Map<Player, PlayerState> players = new EnumMap<>(Player.class);
        players.put(Player.ONE, PlayerState.builder().activePokemon(oneActive).build());
        players.put(Player.TWO, PlayerState.builder().activePokemon(twoActive).build());
        return GameState.builder().currentPlayer(current).players(players).build();
    }
}
