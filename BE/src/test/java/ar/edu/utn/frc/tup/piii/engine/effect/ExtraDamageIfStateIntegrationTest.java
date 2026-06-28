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
import ar.edu.utn.frc.tup.piii.engine.effect.DamageCondition.IfBenchHas;
import ar.edu.utn.frc.tup.piii.engine.effect.DamageCondition.IfDefenderHasAnyDamageCounter;
import ar.edu.utn.frc.tup.piii.engine.effect.DamageCondition.IfDefenderHasType;
import ar.edu.utn.frc.tup.piii.engine.effect.DamageCondition.IfDefenderIsEX;
import ar.edu.utn.frc.tup.piii.engine.effect.DamageCondition.IfHasAnyEnergyType;
import ar.edu.utn.frc.tup.piii.engine.effect.DamageCondition.PerDistinctBasicEnergyType;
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
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * End-to-end RF-01c walkthrough for the game-state-conditional slice of
 * EXTRA_DAMAGE_IF (#466): one attack per condition, verifying the flat bonus
 * reaches {@link AttackResolution#defenderDamage()} when the condition holds.
 */
class ExtraDamageIfStateIntegrationTest {

    private static final CoinFlipper ALWAYS_HEADS = () -> true;
    private static final StatusEffectManager STATUS_EFFECTS =
            new DefaultStatusEffectManager(ALWAYS_HEADS);
    private static final PassiveAbilityRegistry NO_PASSIVES = new PassiveAbilityRegistry(Map.of());

    private static final AttackEffectRegistry REGISTRY = new AttackEffectRegistry(Map.of(
            "Core Splash",
            new ExtraDamageIfEffect(new IfHasAnyEnergyType(Target.ATTACKER, ElementType.PSYCHIC), 30),
            "Tailspin Piledriver",
            new ExtraDamageIfEffect(new IfDefenderHasAnyDamageCounter(), 40),
            "Bite Off",
            new ExtraDamageIfEffect(new IfDefenderIsEX(), 60),
            "Leaf Munch",
            new ExtraDamageIfEffect(new IfDefenderHasType(ElementType.GRASS), 20),
            "Cosmic Spin",
            new ExtraDamageIfEffect(new IfBenchHas("Lunatone"), 30),
            "Colorful Wind",
            new ExtraDamageIfEffect(new PerDistinctBasicEnergyType(Target.ATTACKER), 30)));

    private final DamageCalculator calculator =
            new DefaultDamageCalculator(new DefaultAttackPipeline(fullChain()));

    @Test
    @DisplayName("Core Splash — base 60 + 30 si el atacante tiene Energía Psíquica = 90")
    void coreSplash_withPsychicEnergy_addsThirty() {
        Attack attack = effectAttack("Core Splash", 60, List.of(ElementType.PSYCHIC));
        CardInPlay attacker = pokemon(ElementType.PSYCHIC, CardType.POKEMON_BASICO,
                List.of(ElementType.PSYCHIC));
        CardInPlay defender = pokemon(ElementType.WATER, CardType.POKEMON_BASICO, List.of());

        assertThat(resolve(attack, attacker, defender, List.of()).defenderDamage()).isEqualTo(90);
    }

    @Test
    @DisplayName("Tailspin Piledriver — base 80 + 40 si el defensor ya tiene daño = 120")
    void tailspinPiledriver_defenderHurt_addsForty() {
        Attack attack = effectAttack("Tailspin Piledriver", 80, List.of(ElementType.METAL));
        CardInPlay attacker = pokemon(ElementType.METAL, CardType.POKEMON_BASICO,
                List.of(ElementType.METAL));
        CardInPlay defender = pokemon(ElementType.WATER, CardType.POKEMON_BASICO, List.of());
        defender.setDamageCounters(2);

        assertThat(resolve(attack, attacker, defender, List.of()).defenderDamage()).isEqualTo(120);
    }

    @Test
    @DisplayName("Bite Off — base 60 + 60 si el defensor es Pokémon-EX = 120")
    void biteOff_defenderIsEX_addsSixty() {
        Attack attack = effectAttack("Bite Off", 60, List.of(ElementType.COLORLESS));
        CardInPlay attacker = pokemon(ElementType.COLORLESS, CardType.POKEMON_BASICO,
                List.of(ElementType.COLORLESS));
        CardInPlay defender = pokemon(ElementType.WATER, CardType.POKEMON_EX, List.of());

        assertThat(resolve(attack, attacker, defender, List.of()).defenderDamage()).isEqualTo(120);
    }

    @Test
    @DisplayName("Bite Off — defensor no-EX: queda en la base 60")
    void biteOff_defenderNotEX_keepsBase() {
        Attack attack = effectAttack("Bite Off", 60, List.of(ElementType.COLORLESS));
        CardInPlay attacker = pokemon(ElementType.COLORLESS, CardType.POKEMON_BASICO,
                List.of(ElementType.COLORLESS));
        CardInPlay defender = pokemon(ElementType.WATER, CardType.POKEMON_BASICO, List.of());

        assertThat(resolve(attack, attacker, defender, List.of()).defenderDamage()).isEqualTo(60);
    }

    @Test
    @DisplayName("Leaf Munch — base 10 + 20 si el defensor es de tipo Grass = 30")
    void leafMunch_defenderIsGrass_addsTwenty() {
        Attack attack = effectAttack("Leaf Munch", 10, List.of(ElementType.GRASS));
        CardInPlay attacker = pokemon(ElementType.GRASS, CardType.POKEMON_BASICO,
                List.of(ElementType.GRASS));
        CardInPlay defender = pokemon(ElementType.GRASS, CardType.POKEMON_BASICO, List.of());

        assertThat(resolve(attack, attacker, defender, List.of()).defenderDamage()).isEqualTo(30);
    }

    @Test
    @DisplayName("Cosmic Spin — base 10 + 30 si Lunatone está en la banca propia = 40")
    void cosmicSpin_lunatoneBenched_addsThirty() {
        Attack attack = effectAttack("Cosmic Spin", 10, List.of(ElementType.PSYCHIC));
        CardInPlay attacker = pokemon(ElementType.PSYCHIC, CardType.POKEMON_BASICO,
                List.of(ElementType.PSYCHIC));
        CardInPlay defender = pokemon(ElementType.WATER, CardType.POKEMON_BASICO, List.of());
        CardInPlay lunatone = CardInPlay.builder()
                .card(Card.builder().name("Lunatone").hp(70).build())
                .build();

        assertThat(resolve(attack, attacker, defender, List.of(lunatone)).defenderDamage())
                .isEqualTo(40);
    }

    @Test
    @DisplayName("Colorful Wind — base 30 + 30 por cada tipo de Energía básica distinta (3) = 120")
    void colorfulWind_addsPerDistinctBasicEnergyType() {
        Attack attack = effectAttack("Colorful Wind", 30, List.of(ElementType.COLORLESS));
        CardInPlay attacker = pokemon(ElementType.GRASS, CardType.POKEMON_BASICO,
                List.of(ElementType.GRASS, ElementType.FIRE, ElementType.FIRE, ElementType.WATER));
        CardInPlay defender = pokemon(ElementType.COLORLESS, CardType.POKEMON_BASICO, List.of());

        // 30 + 30 * 3 distinct types (GRASS, FIRE, WATER) = 120
        assertThat(resolve(attack, attacker, defender, List.of()).defenderDamage()).isEqualTo(120);
    }

    // --- harness ----------------------------------------------------------

    private AttackResolution resolve(
            Attack attack, CardInPlay attacker, CardInPlay defender, List<CardInPlay> attackerBench) {
        GameState state = duel(attacker, attackerBench, defender);
        return calculator.compute(state, attack, List.of());
    }

    private static List<AttackHandler> fullChain() {
        return List.of(
                new ValidateEnergyHandler(),
                new ConfusionCheckHandler(ALWAYS_HEADS),
                new AttackerSelectionsHandler(REGISTRY),
                new AttackPrerequisitesHandler(STATUS_EFFECTS),
                new CancelModifiersHandler(REGISTRY),
                new DamageModifiersHandler(REGISTRY),
                new CalculateDamageHandler(NO_PASSIVES),
                new PostDamageEffectsHandler(REGISTRY));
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
}
