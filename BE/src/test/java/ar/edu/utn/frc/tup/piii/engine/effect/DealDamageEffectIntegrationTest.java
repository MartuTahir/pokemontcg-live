package ar.edu.utn.frc.tup.piii.engine.effect;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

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
import ar.edu.utn.frc.tup.piii.engine.damage.handler.PostDamageEffectsHandler;
import ar.edu.utn.frc.tup.piii.engine.damage.handler.ValidateEnergyHandler;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEventPublisher;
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
 * End-to-end RF-01c walkthrough for {@link DealDamageEffect}: wires every
 * handler in order and verifies that recoil and bench-splash damage land in
 * the right fields of {@link AttackResolution} / {@link CardInPlay} so that
 * {@code DefaultAttackProcessor} + {@code DefaultKnockoutResolver} can apply
 * them to the board (#463).
 */
class DealDamageEffectIntegrationTest {

    private static final CoinFlipper ALWAYS_HEADS = () -> true;
    private static final StatusEffectManager STATUS_EFFECTS =
            new DefaultStatusEffectManager(ALWAYS_HEADS);

    private static final MatchEventPublisher NO_EVENTS = mock(MatchEventPublisher.class);
    private static final PassiveAbilityRegistry NO_PASSIVES = new PassiveAbilityRegistry(Map.of());


    private static final AttackEffectRegistry REGISTRY = new AttackEffectRegistry(Map.of(
            "Wood Hammer", new DealDamageEffect(NO_EVENTS, Target.ATTACKER, 10),
            "Earthquake",  new DealDamageEffect(NO_EVENTS, Target.OWN_BENCH, 10)));

    private static final List<AttackHandler> FULL_CHAIN = List.of(
            new ValidateEnergyHandler(),
            new ConfusionCheckHandler(ALWAYS_HEADS),
            new AttackerSelectionsHandler(REGISTRY),
            new AttackPrerequisitesHandler(STATUS_EFFECTS),
            new CancelModifiersHandler(REGISTRY),
            new CalculateDamageHandler(NO_PASSIVES),
            new PostDamageEffectsHandler(REGISTRY));

    private final DamageCalculator calculator =
            new DefaultDamageCalculator(new DefaultAttackPipeline(FULL_CHAIN));

    // ── Recoil (ATTACKER) ────────────────────────────────────────────────────

    @Test
    @DisplayName("Recoil — Wood Hammer (40) devuelve additionalAttackerDamage=10 sin afectar al defensor")
    void woodHammer_recoil_populatesAdditionalAttackerDamage() {
        Attack woodHammer = Attack.builder()
                .name("Wood Hammer")
                .baseDamage(40)
                .energyCost(List.of(ElementType.GRASS, ElementType.COLORLESS, ElementType.COLORLESS))
                .build();

        CardInPlay attacker = pokemonWith(ElementType.GRASS, null, null,
                List.of(ElementType.GRASS, ElementType.COLORLESS, ElementType.COLORLESS));
        CardInPlay defender = pokemonWith(ElementType.FIRE, null, null, List.of());

        GameState state = duel(Player.ONE, attacker, List.of(), defender, List.of());

        AttackResolution resolution = calculator.compute(state, woodHammer, List.of());

        assertThat(resolution.defenderDamage())
                .as("daño al defensor (Wood Hammer base 40, sin weakness)")
                .isEqualTo(40);
        assertThat(resolution.additionalAttackerDamage())
                .as("recoil al atacante (step 7 via DealDamageEffect)")
                .isEqualTo(10);
        assertThat(attacker.getDamageCounters())
                .as("el pipeline no aplica counters al atacante directamente; lo hace DefaultAttackProcessor")
                .isZero();
    }

    // ── Bench splash (OWN_BENCH) ─────────────────────────────────────────────

    @Test
    @DisplayName("Bench damage — Earthquake (90) aplica 1 counter a cada Pokémon de la banca propia")
    void earthquake_ownBench_appliesOneCounterToEachSlot() {
        Attack earthquake = Attack.builder()
                .name("Earthquake")
                .baseDamage(90)
                .energyCost(List.of(
                        ElementType.FIGHTING, ElementType.FIGHTING,
                        ElementType.COLORLESS, ElementType.COLORLESS))
                .build();

        CardInPlay attacker = pokemonWith(ElementType.FIGHTING, null, null,
                List.of(ElementType.FIGHTING, ElementType.FIGHTING,
                        ElementType.COLORLESS, ElementType.COLORLESS));
        CardInPlay defender  = pokemonWith(ElementType.FIRE, null, null, List.of());
        CardInPlay benched1  = pokemonWith(ElementType.GRASS, null, null, List.of());
        CardInPlay benched2  = pokemonWith(ElementType.WATER, null, null, List.of());

        GameState state = duel(Player.ONE, attacker, List.of(benched1, benched2), defender, List.of());

        AttackResolution resolution = calculator.compute(state, earthquake, List.of());

        assertThat(resolution.defenderDamage()).isEqualTo(90);
        assertThat(resolution.additionalAttackerDamage()).isZero();
        assertThat(benched1.getDamageCounters())
                .as("benched1 recibe 1 counter (10 HP de Earthquake)")
                .isEqualTo(1);
        assertThat(benched2.getDamageCounters())
                .as("benched2 recibe 1 counter (10 HP de Earthquake)")
                .isEqualTo(1);
        assertThat(attacker.getDamageCounters())
                .as("el activo atacante no es tocado por el efecto de banca")
                .isZero();
        assertThat(defender.getDamageCounters())
                .as("el activo defensor no es tocado por el efecto de banca")
                .isZero();
    }

    @Test
    @DisplayName("Bench KO threshold — Pokémon de banca con 10 HP alcanza el umbral de KO tras Earthquake")
    void earthquake_benchAtKoThreshold_counterReachesKoThreshold() {
        Attack earthquake = Attack.builder()
                .name("Earthquake")
                .baseDamage(90)
                .energyCost(List.of(
                        ElementType.FIGHTING, ElementType.FIGHTING,
                        ElementType.COLORLESS, ElementType.COLORLESS))
                .build();

        CardInPlay attacker = pokemonWith(ElementType.FIGHTING, null, null,
                List.of(ElementType.FIGHTING, ElementType.FIGHTING,
                        ElementType.COLORLESS, ElementType.COLORLESS));
        CardInPlay defender = pokemonWith(ElementType.FIRE, null, null, List.of());

        // A low-HP benched Pokémon: 10 HP = exactly 1 damage counter away from KO
        CardInPlay fragile = CardInPlay.builder()
                .card(Card.builder().hp(10).elementType(ElementType.GRASS).build())
                .build();

        GameState state = duel(Player.ONE, attacker, List.of(fragile), defender, List.of());
        calculator.compute(state, earthquake, List.of());

        // 1 counter applied by DealDamageEffect; DefaultKnockoutResolver will capture this as KO
        assertThat(fragile.getDamageCounters()).isEqualTo(1);
        assertThat(fragile.getDamageCounters() * 10)
                .as("daño acumulado en HP >= HP del Pokémon → umbral de KO alcanzado")
                .isGreaterThanOrEqualTo(fragile.getCard().getHp());
    }

    // --- helpers ------------------------------------------------------------

    private static CardInPlay pokemonWith(
            ElementType type, ElementType weakness, ElementType resistance,
            List<ElementType> energies) {
        Card card = Card.builder()
                .hp(100)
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

    private static GameState duel(
            Player current,
            CardInPlay oneActive, List<CardInPlay> oneBench,
            CardInPlay twoActive, List<CardInPlay> twoBench) {
        Map<Player, PlayerState> players = new EnumMap<>(Player.class);
        players.put(Player.ONE, PlayerState.builder()
                .activePokemon(oneActive)
                .bench(new ArrayList<>(oneBench))
                .build());
        players.put(Player.TWO, PlayerState.builder()
                .activePokemon(twoActive)
                .bench(new ArrayList<>(twoBench))
                .build());
        return GameState.builder().currentPlayer(current).players(players).build();
    }
}
