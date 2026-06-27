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
import ar.edu.utn.frc.tup.piii.engine.damage.handler.PostDamageEffectsHandler;
import ar.edu.utn.frc.tup.piii.engine.damage.handler.ValidateEnergyHandler;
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
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * End-to-end RF-01c walkthrough for {@link CancelDefenderModifiersEffect}: wires
 * the full handler chain and verifies that the step-5 cancel flags make step-6
 * skip Weakness / Resistance for the registered XY1 attacks (#469).
 */
class CancelDefenderModifiersIntegrationTest {

    private static final CoinFlipper ALWAYS_HEADS = () -> true;
    private static final StatusEffectManager STATUS_EFFECTS =
            new DefaultStatusEffectManager(ALWAYS_HEADS);

    private static final PassiveAbilityRegistry NO_PASSIVES = new PassiveAbilityRegistry(Map.of());


    private static final AttackEffectRegistry REGISTRY = new AttackEffectRegistry(Map.of(
            "Mist Slash",  new CancelDefenderModifiersEffect(false, false, true),
            "Rock Tumble", new CancelDefenderModifiersEffect(false, true, false)));

    private final DamageCalculator calculator = new DefaultDamageCalculator(
            new DefaultAttackPipeline(List.of(
                    new ValidateEnergyHandler(),
                    new ConfusionCheckHandler(ALWAYS_HEADS),
                    new AttackerSelectionsHandler(REGISTRY),
                    new AttackPrerequisitesHandler(STATUS_EFFECTS),
                    new CancelModifiersHandler(REGISTRY),
                    new CalculateDamageHandler(NO_PASSIVES),
                    new PostDamageEffectsHandler(REGISTRY))));

    @Test
    @DisplayName("Mist Slash: defensor débil al tipo, pero el daño NO se duplica")
    void mistSlash_doesNotDoubleAgainstWeakDefender() {
        Attack mistSlash = attack("Mist Slash", 40);
        GameState state = duel(pokemon(ElementType.WATER, null, null),
                pokemon(ElementType.FIRE, ElementType.WATER, null));

        AttackResolution res = calculator.compute(state, mistSlash, List.of());

        assertThat(res.defenderDamage()).isEqualTo(40);   // sin cancelar sería 80
    }

    @Test
    @DisplayName("Rock Tumble: defensor resiste el tipo, pero el daño NO baja −20")
    void rockTumble_ignoresResistance() {
        Attack rockTumble = attack("Rock Tumble", 30);
        GameState state = duel(pokemon(ElementType.FIGHTING, null, null),
                pokemon(ElementType.WATER, null, ElementType.FIGHTING));

        AttackResolution res = calculator.compute(state, rockTumble, List.of());

        assertThat(res.defenderDamage()).isEqualTo(30);   // sin cancelar sería 10
    }

    @Test
    @DisplayName("Control: un ataque no registrado SÍ duplica por debilidad")
    void unregisteredAttack_stillDoublesOnWeakness() {
        Attack plain = attack("Plain Hit", 40);
        GameState state = duel(pokemon(ElementType.WATER, null, null),
                pokemon(ElementType.FIRE, ElementType.WATER, null));

        AttackResolution res = calculator.compute(state, plain, List.of());

        assertThat(res.defenderDamage()).isEqualTo(80);
    }

    // --- helpers ------------------------------------------------------------

    private static Attack attack(String name, int base) {
        return Attack.builder().name(name).baseDamage(base).energyCost(List.of()).build();
    }

    private static CardInPlay pokemon(ElementType type, ElementType weakness, ElementType resistance) {
        return CardInPlay.builder()
                .card(Card.builder().hp(100).elementType(type)
                        .weaknessType(weakness).resistanceType(resistance).build())
                .build();
    }

    private static GameState duel(CardInPlay attacker, CardInPlay defender) {
        Map<Player, PlayerState> players = new EnumMap<>(Player.class);
        players.put(Player.ONE, PlayerState.builder().activePokemon(attacker).build());
        players.put(Player.TWO, PlayerState.builder().activePokemon(defender).build());
        return GameState.builder().currentPlayer(Player.ONE).players(players).build();
    }
}
