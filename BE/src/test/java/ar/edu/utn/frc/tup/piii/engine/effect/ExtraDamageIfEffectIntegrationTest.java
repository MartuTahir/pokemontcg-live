package ar.edu.utn.frc.tup.piii.engine.effect;

import static org.assertj.core.api.Assertions.assertThat;

import ar.edu.utn.frc.tup.piii.engine.damage.AttackHandler;
import ar.edu.utn.frc.tup.piii.engine.damage.AttackResolution;
import ar.edu.utn.frc.tup.piii.engine.damage.DamageCalculator;
import ar.edu.utn.frc.tup.piii.engine.damage.DefaultAttackPipeline;
import ar.edu.utn.frc.tup.piii.engine.damage.DefaultDamageCalculator;
import ar.edu.utn.frc.tup.piii.engine.damage.handler.AttackPrerequisitesHandler;
import ar.edu.utn.frc.tup.piii.engine.damage.handler.AttackerSelectionsHandler;
import ar.edu.utn.frc.tup.piii.engine.damage.handler.CalculateDamageHandler;
import ar.edu.utn.frc.tup.piii.engine.damage.handler.CancelModifiersHandler;
import ar.edu.utn.frc.tup.piii.engine.damage.handler.ConfusionCheckHandler;
import ar.edu.utn.frc.tup.piii.engine.damage.handler.DamageModifiersHandler;
import ar.edu.utn.frc.tup.piii.engine.damage.handler.PostDamageEffectsHandler;
import ar.edu.utn.frc.tup.piii.engine.damage.handler.ValidateEnergyHandler;
import ar.edu.utn.frc.tup.piii.engine.effect.DamageCondition.PerDamageCounter;
import ar.edu.utn.frc.tup.piii.engine.effect.DamageCondition.PerEnergyAttached;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Attack;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.ElementType;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import ar.edu.utn.frc.tup.piii.engine.effect.ability.passive.PassiveAbilityRegistry;
import ar.edu.utn.frc.tup.piii.engine.status.CoinFlipper;
import ar.edu.utn.frc.tup.piii.engine.status.DefaultStatusEffectManager;
import ar.edu.utn.frc.tup.piii.engine.status.StatusEffectManager;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * End-to-end RF-01c walkthrough for the per-unit ("for each ...") slice of the
 * EXTRA_DAMAGE_IF family (#466): wires the full handler chain — including
 * {@code DamageModifiersHandler} — and verifies the conditional bonus reaches
 * {@link AttackResolution#defenderDamage()} folded into the base before Weakness.
 */
class ExtraDamageIfEffectIntegrationTest {

    private static final CoinFlipper ALWAYS_HEADS = () -> true;
    private static final StatusEffectManager STATUS_EFFECTS =
            new DefaultStatusEffectManager(ALWAYS_HEADS);
    private static final PassiveAbilityRegistry NO_PASSIVES = new PassiveAbilityRegistry(Map.of());

    private static final AttackEffectRegistry REGISTRY = new AttackEffectRegistry(Map.of(
            "Blaze Ball",  new ExtraDamageIfEffect(new PerEnergyAttached(Target.ATTACKER, ElementType.FIRE), 20),
            "Rage",        new ExtraDamageIfEffect(new PerDamageCounter(Target.ATTACKER), 10),
            "Second Bite", new ExtraDamageIfEffect(new PerDamageCounter(Target.DEFENDER), 10)));

    private static final List<AttackHandler> FULL_CHAIN = List.of(
            new ValidateEnergyHandler(),
            new ConfusionCheckHandler(ALWAYS_HEADS),
            new AttackerSelectionsHandler(REGISTRY),
            new AttackPrerequisitesHandler(STATUS_EFFECTS),
            new CancelModifiersHandler(REGISTRY),
            new DamageModifiersHandler(REGISTRY),
            new CalculateDamageHandler(NO_PASSIVES),
            new PostDamageEffectsHandler(REGISTRY));

    private final DamageCalculator calculator =
            new DefaultDamageCalculator(new DefaultAttackPipeline(FULL_CHAIN));

    @Test
    @DisplayName("Blaze Ball — base 50 + 20 por cada Fire Energy del atacante (3 Fire) = 110")
    void blazeBall_addsTwentyPerFireEnergy() {
        Attack blazeBall = Attack.builder()
                .name("Blaze Ball")
                .baseDamage(50)
                .energyCost(List.of(ElementType.FIRE, ElementType.FIRE))
                .build();
        CardInPlay attacker = pokemonWith(ElementType.FIRE, null, null,
                List.of(ElementType.FIRE, ElementType.FIRE, ElementType.FIRE));
        CardInPlay defender = pokemonWith(ElementType.WATER, null, null, List.of());
        GameState state = duel(Player.ONE, attacker, defender);

        AttackResolution resolution = calculator.compute(state, blazeBall, List.of());

        // 50 + 20*3 = 110
        assertThat(resolution.defenderDamage()).isEqualTo(110);
    }

    @Test
    @DisplayName("Blaze Ball — el bono por energía se duplica junto con la base si hay debilidad")
    void blazeBall_bonusIsDoubledByWeakness() {
        Attack blazeBall = Attack.builder()
                .name("Blaze Ball")
                .baseDamage(50)
                .energyCost(List.of(ElementType.FIRE, ElementType.FIRE))
                .build();
        CardInPlay attacker = pokemonWith(ElementType.FIRE, null, null,
                List.of(ElementType.FIRE, ElementType.FIRE));
        // Defender weak to Fire.
        CardInPlay defender = pokemonWith(ElementType.GRASS, ElementType.FIRE, null, List.of());
        GameState state = duel(Player.ONE, attacker, defender);

        AttackResolution resolution = calculator.compute(state, blazeBall, List.of());

        // (50 + 20*2) * 2 = 180
        assertThat(resolution.defenderDamage()).isEqualTo(180);
    }

    @Test
    @DisplayName("Rage — base 20 + 10 por cada damage counter del atacante (4) = 60")
    void rage_addsTenPerOwnDamageCounter() {
        Attack rage = Attack.builder()
                .name("Rage")
                .baseDamage(20)
                .energyCost(List.of(ElementType.COLORLESS, ElementType.COLORLESS))
                .build();
        CardInPlay attacker = pokemonWith(ElementType.COLORLESS, null, null,
                List.of(ElementType.COLORLESS, ElementType.COLORLESS));
        attacker.setDamageCounters(4);
        CardInPlay defender = pokemonWith(ElementType.WATER, null, null, List.of());
        GameState state = duel(Player.ONE, attacker, defender);

        AttackResolution resolution = calculator.compute(state, rage, List.of());

        // 20 + 10*4 = 60
        assertThat(resolution.defenderDamage()).isEqualTo(60);
    }

    @Test
    @DisplayName("Second Bite — base 10 + 10 por cada damage counter del DEFENSOR (3) = 40")
    void secondBite_addsTenPerDefenderDamageCounter() {
        Attack secondBite = Attack.builder()
                .name("Second Bite")
                .baseDamage(10)
                .energyCost(List.of(ElementType.COLORLESS))
                .build();
        CardInPlay attacker = pokemonWith(ElementType.COLORLESS, null, null,
                List.of(ElementType.COLORLESS));
        CardInPlay defender = pokemonWith(ElementType.WATER, null, null, List.of());
        defender.setDamageCounters(3);
        GameState state = duel(Player.ONE, attacker, defender);

        AttackResolution resolution = calculator.compute(state, secondBite, List.of());

        // 10 + 10*3 = 40
        assertThat(resolution.defenderDamage()).isEqualTo(40);
    }

    // --- helpers ------------------------------------------------------------

    private static CardInPlay pokemonWith(
            ElementType type, ElementType weakness, ElementType resistance,
            List<ElementType> energies) {
        Card card = Card.builder()
                .hp(200)
                .elementType(type)
                .weaknessType(weakness)
                .resistanceType(resistance)
                .build();
        List<Card> attached = new ArrayList<>();
        for (ElementType e : energies) {
            attached.add(Card.builder().elementType(e).build());
        }
        return CardInPlay.builder().card(card).attachedEnergies(attached).build();
    }

    private static GameState duel(Player current, CardInPlay oneActive, CardInPlay twoActive) {
        Map<Player, PlayerState> players = new EnumMap<>(Player.class);
        players.put(Player.ONE, PlayerState.builder()
                .activePokemon(oneActive)
                .bench(new ArrayList<>())
                .build());
        players.put(Player.TWO, PlayerState.builder()
                .activePokemon(twoActive)
                .bench(new ArrayList<>())
                .build());
        return GameState.builder().currentPlayer(current).players(players).build();
    }
}
