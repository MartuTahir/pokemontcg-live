package ar.edu.utn.frc.tup.piii.engine.effect;

import static org.assertj.core.api.Assertions.assertThat;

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
import ar.edu.utn.frc.tup.piii.engine.effect.modifier.DamageReductionEffect;
import ar.edu.utn.frc.tup.piii.engine.effect.modifier.DisableAbilityEffect;
import ar.edu.utn.frc.tup.piii.engine.effect.modifier.DisableAttackEffect;
import ar.edu.utn.frc.tup.piii.engine.effect.modifier.DisableRetreatEffect;
import ar.edu.utn.frc.tup.piii.engine.effect.modifier.ParryOnAttackEffect;
import ar.edu.utn.frc.tup.piii.engine.effect.modifier.PreventDamageEffect;
import ar.edu.utn.frc.tup.piii.engine.effect.modifier.ReuseLockEffect;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Attack;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.ElementType;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import ar.edu.utn.frc.tup.piii.engine.modifier.ActiveModifier;
import ar.edu.utn.frc.tup.piii.engine.modifier.DamageReductionModifier;
import ar.edu.utn.frc.tup.piii.engine.modifier.DisableAbilityModifier;
import ar.edu.utn.frc.tup.piii.engine.modifier.DisableAttackModifier;
import ar.edu.utn.frc.tup.piii.engine.modifier.DisableRetreatModifier;
import ar.edu.utn.frc.tup.piii.engine.modifier.ParryOnAttackModifier;
import ar.edu.utn.frc.tup.piii.engine.modifier.PreventDamageModifier;
import ar.edu.utn.frc.tup.piii.engine.modifier.ReuseLockModifier;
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

class ModifierEffectsIntegrationTest {

    private static final CoinFlipper ALWAYS_HEADS = () -> true;
    private static final StatusEffectManager STATUS_EFFECTS = new DefaultStatusEffectManager(ALWAYS_HEADS);
    private static final PassiveAbilityRegistry NO_PASSIVES = new PassiveAbilityRegistry(Map.of());

    private final AttackEffectRegistry registry = new AttackEffectRegistry(Map.ofEntries(
            Map.entry("Gastro Acid", new DisableAbilityEffect(Target.DEFENDER)),
            Map.entry("Corner", new DisableRetreatEffect(Target.DEFENDER)),
            Map.entry("Harden", new PreventDamageEffect(Target.ATTACKER)),
            Map.entry("Mental Panic", new ParryOnAttackEffect(ALWAYS_HEADS)),
            Map.entry("King's Shield", new CompositeEffect(List.of(
                    new PreventDamageEffect(Target.ATTACKER),
                    new ReuseLockEffect()
            ))),
            Map.entry("X Blast", new ReuseLockEffect()),
            Map.entry("Rock Wrecker", new DisableAttackEffect(Target.ATTACKER)),
            Map.entry("Leaf Guard", new DamageReductionEffect(Target.ATTACKER, 20))
    ));

    private final DamageCalculator calculator = new DefaultDamageCalculator(
            new DefaultAttackPipeline(List.of(
                    new ValidateEnergyHandler(),
                    new ConfusionCheckHandler(ALWAYS_HEADS),
                    new AttackerSelectionsHandler(registry),
                    new AttackPrerequisitesHandler(STATUS_EFFECTS),
                    new CancelModifiersHandler(registry),
                    new CalculateDamageHandler(NO_PASSIVES),
                    new PostDamageEffectsHandler(registry)
            ))
    );

    @Test
    @DisplayName("Gastro Acid aplica DisableAbilityModifier al defensor")
    void gastroAcid_appliesDisableAbility() {
        GameState state = duel();
        calculator.compute(state, attack("Gastro Acid"), List.of());

        CardInPlay defender = state.getPlayers().get(Player.TWO).getActivePokemon();
        assertThat(defender.getActiveModifiers()).hasSize(1);
        ActiveModifier mod = defender.getActiveModifiers().get(0);
        assertThat(mod).isInstanceOf(DisableAbilityModifier.class);
        assertThat(mod.owner()).isEqualTo(Player.TWO);
        assertThat(mod.turnsRemaining()).isEqualTo(1);
    }

    @Test
    @DisplayName("Corner aplica DisableRetreatModifier al defensor")
    void corner_appliesDisableRetreat() {
        GameState state = duel();
        calculator.compute(state, attack("Corner"), List.of());

        CardInPlay defender = state.getPlayers().get(Player.TWO).getActivePokemon();
        assertThat(defender.getActiveModifiers()).hasSize(1);
        ActiveModifier mod = defender.getActiveModifiers().get(0);
        assertThat(mod).isInstanceOf(DisableRetreatModifier.class);
        assertThat(mod.owner()).isEqualTo(Player.TWO);
        assertThat(mod.turnsRemaining()).isEqualTo(1);
    }

    @Test
    @DisplayName("Harden aplica PreventDamageModifier al atacante")
    void harden_appliesPreventDamage() {
        GameState state = duel();
        calculator.compute(state, attack("Harden"), List.of());

        CardInPlay attacker = state.getPlayers().get(Player.ONE).getActivePokemon();
        assertThat(attacker.getActiveModifiers()).hasSize(1);
        ActiveModifier mod = attacker.getActiveModifiers().get(0);
        assertThat(mod).isInstanceOf(PreventDamageModifier.class);
        assertThat(mod.owner()).isEqualTo(Player.TWO); // Active in opponent's turn
        assertThat(mod.turnsRemaining()).isEqualTo(1);
    }

    @Test
    @DisplayName("Mental Panic aplica ParryOnAttackModifier al atacante")
    void mentalPanic_appliesParryOnAttack() {
        GameState state = duel();
        calculator.compute(state, attack("Mental Panic"), List.of());

        CardInPlay attacker = state.getPlayers().get(Player.ONE).getActivePokemon();
        assertThat(attacker.getActiveModifiers()).hasSize(1);
        ActiveModifier mod = attacker.getActiveModifiers().get(0);
        assertThat(mod).isInstanceOf(ParryOnAttackModifier.class);
        assertThat(mod.owner()).isEqualTo(Player.TWO); // Active in opponent's turn
        assertThat(mod.turnsRemaining()).isEqualTo(1);
    }

    @Test
    @DisplayName("King's Shield aplica PreventDamageModifier y ReuseLockModifier al atacante")
    void kingsShield_appliesBothModifiers() {
        GameState state = duel();
        calculator.compute(state, attack("King's Shield"), List.of());

        CardInPlay attacker = state.getPlayers().get(Player.ONE).getActivePokemon();
        assertThat(attacker.getActiveModifiers()).hasSize(2);
        
        PreventDamageModifier prevent = attacker.findModifier(PreventDamageModifier.class).orElseThrow();
        assertThat(prevent.owner()).isEqualTo(Player.TWO);
        assertThat(prevent.turnsRemaining()).isEqualTo(1);

        ReuseLockModifier lock = attacker.findModifier(ReuseLockModifier.class).orElseThrow();
        assertThat(lock.attackName()).isEqualTo("King's Shield");
        assertThat(lock.owner()).isEqualTo(Player.ONE); // Active in attacker's next turn
        // 2 = self-applied modifier: +1 compensa el tick del cierre de este mismo turno.
        assertThat(lock.turnsRemaining()).isEqualTo(2);
    }

    @Test
    @DisplayName("X Blast aplica ReuseLockModifier al atacante")
    void xBlast_appliesReuseLock() {
        GameState state = duel();
        calculator.compute(state, attack("X Blast"), List.of());

        CardInPlay attacker = state.getPlayers().get(Player.ONE).getActivePokemon();
        assertThat(attacker.getActiveModifiers()).hasSize(1);
        ActiveModifier mod = attacker.getActiveModifiers().get(0);
        assertThat(mod).isInstanceOf(ReuseLockModifier.class);
        assertThat(((ReuseLockModifier) mod).attackName()).isEqualTo("X Blast");
        assertThat(mod.owner()).isEqualTo(Player.ONE);
        // 2 = self-applied modifier: +1 compensa el tick del cierre de este mismo turno.
        assertThat(mod.turnsRemaining()).isEqualTo(2);
    }

    @Test
    @DisplayName("Rock Wrecker aplica DisableAttackModifier al atacante")
    void rockWrecker_appliesDisableAttack() {
        GameState state = duel();
        calculator.compute(state, attack("Rock Wrecker"), List.of());

        CardInPlay attacker = state.getPlayers().get(Player.ONE).getActivePokemon();
        assertThat(attacker.getActiveModifiers()).hasSize(1);
        ActiveModifier mod = attacker.getActiveModifiers().get(0);
        assertThat(mod).isInstanceOf(DisableAttackModifier.class);
        assertThat(mod.owner()).isEqualTo(Player.ONE);
        // 2 = self-applied modifier: +1 compensa el tick del cierre de este mismo turno.
        assertThat(mod.turnsRemaining()).isEqualTo(2);
    }

    @Test
    @DisplayName("Leaf Guard aplica DamageReductionModifier al atacante")
    void leafGuard_appliesDamageReduction() {
        GameState state = duel();
        calculator.compute(state, attack("Leaf Guard"), List.of());

        CardInPlay attacker = state.getPlayers().get(Player.ONE).getActivePokemon();
        assertThat(attacker.getActiveModifiers()).hasSize(1);
        ActiveModifier mod = attacker.getActiveModifiers().get(0);
        assertThat(mod).isInstanceOf(DamageReductionModifier.class);
        assertThat(((DamageReductionModifier) mod).amount()).isEqualTo(20);
        assertThat(mod.owner()).isEqualTo(Player.TWO);
        assertThat(mod.turnsRemaining()).isEqualTo(1);
    }

    // --- helpers ------------------------------------------------------------

    private static Attack attack(String name) {
        return Attack.builder()
                .name(name)
                .baseDamage(0)
                .energyCost(List.of(ElementType.COLORLESS))
                .build();
    }

    private static GameState duel() {
        Map<Player, PlayerState> players = new EnumMap<>(Player.class);
        players.put(Player.ONE, PlayerState.builder()
                .activePokemon(pokemon("xy1-1"))
                .build());
        players.put(Player.TWO, PlayerState.builder()
                .activePokemon(pokemon("xy1-2"))
                .build());
        return GameState.builder().currentPlayer(Player.ONE).players(players).build();
    }

    private static CardInPlay pokemon(String id) {
        Card card = Card.builder().id(id).hp(100).elementType(ElementType.COLORLESS).build();
        return CardInPlay.builder().card(card).attachedEnergies(List.of(Card.builder().elementType(ElementType.COLORLESS).build())).build();
    }
}
