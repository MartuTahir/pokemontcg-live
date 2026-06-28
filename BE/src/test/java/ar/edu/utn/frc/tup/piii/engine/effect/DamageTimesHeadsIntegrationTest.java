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
import ar.edu.utn.frc.tup.piii.engine.effect.DamageCondition.PerBenchedPokemon;
import ar.edu.utn.frc.tup.piii.engine.effect.DamageCondition.PerDamageCounter;
import ar.edu.utn.frc.tup.piii.engine.effect.DamageCondition.PerEnergyAttached;
import ar.edu.utn.frc.tup.piii.engine.effect.DamageCondition.PerTotalEnergyAttached;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Attack;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.CardType;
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
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * RF-01c end-to-end for the DMG_TIMES_X slice of #468 — one attack per
 * {@link FlipSource} variant plus the two state-only attacks (Raichu, Wigglytuff)
 * that piggyback on #466's {@link ExtraDamageIfEffect}. Asserts that the
 * dynamic base reaches {@code AttackResolution#defenderDamage()}.
 */
class DamageTimesHeadsIntegrationTest {

    private static final CoinFlipper ALL_TAILS = () -> false;
    private static final StatusEffectManager STATUS_EFFECTS =
            new DefaultStatusEffectManager(ALL_TAILS);
    private static final PassiveAbilityRegistry NO_PASSIVES = new PassiveAbilityRegistry(Map.of());

    @Test
    @DisplayName("Pin Missile (FixedFlips 4 → 3 heads) — base 0 + 10×3 = 30")
    void pinMissile_threeHeadsOutOfFour_dealsThirty() {
        CoinFlipper coin = scripted(List.of(true, true, true, false));
        DamageCalculator calculator = calculatorWith(Map.of(
                "Pin Missile",
                new DamageTimesHeadsEffect(coin, new FlipSource.FixedFlips(4), 10)));

        Attack attack = effectAttack("Pin Missile", 0, List.of(ElementType.GRASS));
        CardInPlay attacker = pokemon(ElementType.GRASS, CardType.POKEMON_BASICO,
                List.of(ElementType.GRASS));
        CardInPlay defender = pokemon(ElementType.FIRE, CardType.POKEMON_BASICO, List.of());

        assertThat(resolve(calculator, attack, attacker, defender, List.of(), 0)
                .defenderDamage()).isEqualTo(30);
    }

    @Test
    @DisplayName("Continuous Tumble (FlipUntilTails: 4 heads streak) — base 0 + 30×4 = 120")
    void continuousTumble_fourHeadStreak_dealsHundredTwenty() {
        CoinFlipper coin = scripted(List.of(true, true, true, true, false));
        DamageCalculator calculator = calculatorWith(Map.of(
                "Continuous Tumble",
                new DamageTimesHeadsEffect(coin, new FlipSource.FlipUntilTails(), 30)));

        Attack attack = effectAttack("Continuous Tumble", 0, List.of(ElementType.GRASS));
        CardInPlay attacker = pokemon(ElementType.GRASS, CardType.POKEMON_BASICO,
                List.of(ElementType.GRASS));
        CardInPlay defender = pokemon(ElementType.FIRE, CardType.POKEMON_BASICO, List.of());

        assertThat(resolve(calculator, attack, attacker, defender, List.of(), 0)
                .defenderDamage()).isEqualTo(120);
    }

    @Test
    @DisplayName("Rock Black (FlipPerCondition: 2 Fighting attached → 2 flips → 2 heads) → 50×2 = 100")
    void rockBlack_twoFightingTwoHeads_dealsHundred() {
        CoinFlipper coin = scripted(List.of(true, true));
        DamageCalculator calculator = calculatorWith(Map.of(
                "Rock Black",
                new DamageTimesHeadsEffect(coin,
                        new FlipSource.FlipPerCondition(
                                new PerEnergyAttached(Target.ATTACKER, ElementType.FIGHTING)),
                        50)));

        Attack attack = effectAttack("Rock Black", 0, List.of(ElementType.FIGHTING));
        CardInPlay attacker = pokemon(ElementType.FIGHTING, CardType.POKEMON_BASICO,
                List.of(ElementType.FIGHTING, ElementType.FIGHTING));
        CardInPlay defender = pokemon(ElementType.GRASS, CardType.POKEMON_BASICO, List.of());

        assertThat(resolve(calculator, attack, attacker, defender, List.of(), 0)
                .defenderDamage()).isEqualTo(100);
    }

    @Test
    @DisplayName("Seething Anger (FlipPerCondition: 3 damage counters → 3 flips → 1 head) → 30×1 = 30")
    void seethingAnger_threeCountersOneHead_dealsThirty() {
        CoinFlipper coin = scripted(List.of(false, true, false));
        DamageCalculator calculator = calculatorWith(Map.of(
                "Seething Anger",
                new DamageTimesHeadsEffect(coin,
                        new FlipSource.FlipPerCondition(new PerDamageCounter(Target.ATTACKER)),
                        30)));

        Attack attack = effectAttack("Seething Anger", 0, List.of(ElementType.COLORLESS));
        CardInPlay attacker = pokemon(ElementType.COLORLESS, CardType.POKEMON_BASICO,
                List.of(ElementType.COLORLESS));
        CardInPlay defender = pokemon(ElementType.FIGHTING, CardType.POKEMON_BASICO, List.of());

        assertThat(resolve(calculator, attack, attacker, defender, List.of(), 3)
                .defenderDamage()).isEqualTo(30);
    }

    @Test
    @DisplayName("Circle Circuit (Raichu, 3 benched) — reusa ExtraDamageIfEffect + PerBenchedPokemon → 20×3 = 60")
    void circleCircuit_threeBenched_dealsSixty() {
        DamageCalculator calculator = calculatorWith(Map.of(
                "Circle Circuit",
                new ExtraDamageIfEffect(new PerBenchedPokemon(), 20)));

        Attack attack = effectAttack("Circle Circuit", 0, List.of(ElementType.LIGHTNING));
        CardInPlay attacker = pokemon(ElementType.LIGHTNING, CardType.POKEMON_BASICO,
                List.of(ElementType.LIGHTNING));
        CardInPlay defender = pokemon(ElementType.WATER, CardType.POKEMON_BASICO, List.of());
        CardInPlay benched1 = pokemon(ElementType.LIGHTNING, CardType.POKEMON_BASICO, List.of());
        CardInPlay benched2 = pokemon(ElementType.LIGHTNING, CardType.POKEMON_BASICO, List.of());
        CardInPlay benched3 = pokemon(ElementType.LIGHTNING, CardType.POKEMON_BASICO, List.of());

        assertThat(resolve(calculator, attack, attacker, defender,
                List.of(benched1, benched2, benched3), 0).defenderDamage()).isEqualTo(60);
    }

    @Test
    @DisplayName("Balloon Barrage (Wigglytuff, 4 energías cualquier tipo) — PerTotalEnergyAttached → 20×4 = 80")
    void balloonBarrage_fourTotalEnergy_dealsEighty() {
        DamageCalculator calculator = calculatorWith(Map.of(
                "Balloon Barrage",
                new ExtraDamageIfEffect(new PerTotalEnergyAttached(Target.ATTACKER), 20)));

        Attack attack = effectAttack("Balloon Barrage", 0, List.of(ElementType.COLORLESS));
        CardInPlay attacker = pokemon(ElementType.FAIRY, CardType.POKEMON_BASICO,
                List.of(ElementType.FAIRY, ElementType.COLORLESS, ElementType.PSYCHIC, ElementType.FAIRY));
        CardInPlay defender = pokemon(ElementType.GRASS, CardType.POKEMON_BASICO, List.of());

        assertThat(resolve(calculator, attack, attacker, defender, List.of(), 0)
                .defenderDamage()).isEqualTo(80);
    }

    // --- harness ----------------------------------------------------------

    private static AttackResolution resolve(
            DamageCalculator calculator,
            Attack attack, CardInPlay attacker, CardInPlay defender,
            List<CardInPlay> attackerBench, int attackerCounters) {
        attacker.setDamageCounters(attackerCounters);
        GameState state = duel(attacker, attackerBench, defender);
        return calculator.compute(state, attack, List.of());
    }

    private static DamageCalculator calculatorWith(Map<String, AttackEffectStrategy> entries) {
        AttackEffectRegistry registry = new AttackEffectRegistry(entries);
        return new DefaultDamageCalculator(new DefaultAttackPipeline(List.of(
                new ValidateEnergyHandler(),
                new ConfusionCheckHandler(ALL_TAILS),
                new AttackerSelectionsHandler(registry),
                new AttackPrerequisitesHandler(STATUS_EFFECTS),
                new CancelModifiersHandler(registry),
                new DamageModifiersHandler(registry),
                new CalculateDamageHandler(NO_PASSIVES),
                new PostDamageEffectsHandler(registry))));
    }

    private static Attack effectAttack(String name, int baseDamage, List<ElementType> cost) {
        return Attack.builder().name(name).baseDamage(baseDamage).energyCost(cost).build();
    }

    private static CardInPlay pokemon(ElementType type, CardType cardType, List<ElementType> energies) {
        Card card = Card.builder().hp(200).type(cardType).elementType(type).build();
        List<Card> attached = new ArrayList<>();
        for (ElementType e : energies) {
            attached.add(Card.builder().elementType(e).build());
        }
        return CardInPlay.builder().card(card).attachedEnergies(attached).build();
    }

    private static GameState duel(
            CardInPlay oneActive, List<CardInPlay> oneBench, CardInPlay twoActive) {
        Map<Player, PlayerState> players = new EnumMap<>(Player.class);
        players.put(Player.ONE, PlayerState.builder()
                .activePokemon(oneActive).bench(new ArrayList<>(oneBench)).build());
        players.put(Player.TWO, PlayerState.builder()
                .activePokemon(twoActive).bench(new ArrayList<>()).build());
        return GameState.builder().currentPlayer(Player.ONE).players(players).build();
    }

    private static CoinFlipper scripted(List<Boolean> sequence) {
        Iterator<Boolean> it = sequence.iterator();
        return () -> {
            if (!it.hasNext()) {
                throw new IllegalStateException("scripted coin exhausted");
            }
            return it.next();
        };
    }
}
