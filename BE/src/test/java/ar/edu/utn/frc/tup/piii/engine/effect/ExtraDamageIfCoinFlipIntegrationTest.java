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
import ar.edu.utn.frc.tup.piii.engine.effect.DamageCondition.Always;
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
 * End-to-end RF-01c walkthrough for the coin-flip slice of EXTRA_DAMAGE_IF
 * (#466): "Flip a coin. If heads, this attack does N more damage", modelled as
 * {@code onHeads(ExtraDamageIfEffect(Always, N))}. The same flip drives both
 * branches, so the bonus lands on heads and vanishes on tails.
 */
class ExtraDamageIfCoinFlipIntegrationTest {

    private static final CoinFlipper HEADS = () -> true;
    private static final CoinFlipper TAILS = () -> false;
    private static final PassiveAbilityRegistry NO_PASSIVES = new PassiveAbilityRegistry(Map.of());

    @Test
    @DisplayName("Aerial Ace — cara: base 10 + 30 = 40")
    void aerialAce_onHeads_addsBonus() {
        AttackResolution resolution = resolvePummelLike("Aerial Ace", 10, 30, HEADS);

        assertThat(resolution.defenderDamage()).isEqualTo(40);
    }

    @Test
    @DisplayName("Aerial Ace — cruz: queda en la base 10")
    void aerialAce_onTails_keepsBase() {
        AttackResolution resolution = resolvePummelLike("Aerial Ace", 10, 30, TAILS);

        assertThat(resolution.defenderDamage()).isEqualTo(10);
    }

    @Test
    @DisplayName("Pummel — cara: base 20 + 20 = 40")
    void pummel_onHeads_addsBonus() {
        AttackResolution resolution = resolvePummelLike("Pummel", 20, 20, HEADS);

        assertThat(resolution.defenderDamage()).isEqualTo(40);
    }

    // --- harness ----------------------------------------------------------

    private static AttackResolution resolvePummelLike(
            String attackName, int baseDamage, int bonus, CoinFlipper flip) {
        AttackEffectRegistry registry = new AttackEffectRegistry(Map.of(
                attackName, new IfHeadsEffect(flip, new ExtraDamageIfEffect(new Always(), bonus))));
        DamageCalculator calculator = new DefaultDamageCalculator(
                new DefaultAttackPipeline(fullChain(registry)));

        Attack attack = Attack.builder()
                .name(attackName)
                .baseDamage(baseDamage)
                .energyCost(List.of(ElementType.COLORLESS))
                .build();
        CardInPlay attacker = pokemon(ElementType.COLORLESS, List.of(ElementType.COLORLESS));
        CardInPlay defender = pokemon(ElementType.WATER, List.of());
        GameState state = duel(attacker, defender);

        return calculator.compute(state, attack, List.of());
    }

    private static List<AttackHandler> fullChain(AttackEffectRegistry registry) {
        StatusEffectManager statusEffects = new DefaultStatusEffectManager(HEADS);
        return List.of(
                new ValidateEnergyHandler(),
                new ConfusionCheckHandler(HEADS),
                new AttackerSelectionsHandler(registry),
                new AttackPrerequisitesHandler(statusEffects),
                new CancelModifiersHandler(registry),
                new DamageModifiersHandler(registry),
                new CalculateDamageHandler(NO_PASSIVES),
                new PostDamageEffectsHandler(registry));
    }

    private static CardInPlay pokemon(ElementType type, List<ElementType> energies) {
        Card card = Card.builder().hp(200).elementType(type).build();
        List<Card> attached = new ArrayList<>();
        for (ElementType e : energies) {
            attached.add(Card.builder().elementType(e).build());
        }
        return CardInPlay.builder().card(card).attachedEnergies(attached).build();
    }

    private static GameState duel(CardInPlay oneActive, CardInPlay twoActive) {
        Map<Player, PlayerState> players = new EnumMap<>(Player.class);
        players.put(Player.ONE, PlayerState.builder()
                .activePokemon(oneActive).bench(new ArrayList<>()).build());
        players.put(Player.TWO, PlayerState.builder()
                .activePokemon(twoActive).bench(new ArrayList<>()).build());
        return GameState.builder().currentPlayer(Player.ONE).players(players).build();
    }
}
