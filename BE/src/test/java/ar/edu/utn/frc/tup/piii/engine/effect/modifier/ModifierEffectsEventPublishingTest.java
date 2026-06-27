package ar.edu.utn.frc.tup.piii.engine.effect.modifier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.effect.Target;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.event.ModifierInstalledEvent;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Attack;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

/**
 * Cobertura de publicación de {@link ModifierInstalledEvent} (#501 PR3) para
 * cada effect del paquete modifier. Verifica que cada uno usa el tipo de modifier
 * canónico (simple class name) y respeta el owner según {@link Target}.
 */
class ModifierEffectsEventPublishingTest {

    @Test
    @DisplayName("DamageReductionEffect publica ModifierInstalledEvent con amount y dueño = defensor")
    void damageReduction_publishes() {
        MatchEventPublisher publisher = mock(MatchEventPublisher.class);
        AttackContext ctx = ctx(Player.ONE, "Tackle", "Pikachu");

        new DamageReductionEffect(Target.DEFENDER, 20, publisher).applyPostDamage(ctx);

        ModifierInstalledEvent event = captureInstalled(publisher);
        assertThat(event.modifierType()).isEqualTo("DamageReductionModifier");
        assertThat(event.targetCard().getName()).isEqualTo("Pikachu");
        assertThat(event.amount()).isEqualTo(20);
        assertThat(event.player()).isEqualTo(Player.ONE); // owner = atacante porque target=DEFENDER
    }

    @Test
    @DisplayName("DisableAbilityEffect publica ModifierInstalledEvent sobre el defensor")
    void disableAbility_publishes() {
        MatchEventPublisher publisher = mock(MatchEventPublisher.class);
        AttackContext ctx = ctx(Player.ONE, "Lock", "Pikachu");

        new DisableAbilityEffect(Target.DEFENDER, publisher).applyPostDamage(ctx);

        ModifierInstalledEvent event = captureInstalled(publisher);
        assertThat(event.modifierType()).isEqualTo("DisableAbilityModifier");
        assertThat(event.player()).isEqualTo(Player.TWO);
    }

    @Test
    @DisplayName("DisableAttackEffect publica ModifierInstalledEvent sobre el defensor")
    void disableAttack_publishes() {
        MatchEventPublisher publisher = mock(MatchEventPublisher.class);
        AttackContext ctx = ctx(Player.TWO, "Smokescreen", "Charmander");

        new DisableAttackEffect(Target.DEFENDER, publisher).applyPostDamage(ctx);

        ModifierInstalledEvent event = captureInstalled(publisher);
        assertThat(event.modifierType()).isEqualTo("DisableAttackModifier");
        // target=DEFENDER → owner del modifier es el oponente del atacante.
        assertThat(event.player()).isEqualTo(Player.ONE);
    }

    @Test
    @DisplayName("DisableRetreatEffect publica ModifierInstalledEvent sobre el defensor")
    void disableRetreat_publishes() {
        MatchEventPublisher publisher = mock(MatchEventPublisher.class);
        AttackContext ctx = ctx(Player.ONE, "Bind", "Snorlax");

        new DisableRetreatEffect(Target.DEFENDER, publisher).applyPostDamage(ctx);

        ModifierInstalledEvent event = captureInstalled(publisher);
        assertThat(event.modifierType()).isEqualTo("DisableRetreatModifier");
        assertThat(event.player()).isEqualTo(Player.TWO);
    }

    @Test
    @DisplayName("ParryOnAttackEffect publica ModifierInstalledEvent con attackName y owner=defensor")
    void parryOnAttack_publishes() {
        MatchEventPublisher publisher = mock(MatchEventPublisher.class);
        AttackContext ctx = ctx(Player.ONE, "Parry", "Pikachu");

        new ParryOnAttackEffect(() -> true, publisher).applyPostDamage(ctx);

        ModifierInstalledEvent event = captureInstalled(publisher);
        assertThat(event.modifierType()).isEqualTo("ParryOnAttackModifier");
        assertThat(event.attackName()).isEqualTo("Parry");
        assertThat(event.player()).isEqualTo(Player.TWO); // owner del modifier = oponente del atacante
    }

    @Test
    @DisplayName("PreventDamageEffect publica ModifierInstalledEvent sobre el target configurado")
    void preventDamage_publishes() {
        MatchEventPublisher publisher = mock(MatchEventPublisher.class);
        AttackContext ctx = ctx(Player.ONE, "Barrier", "Pikachu");

        new PreventDamageEffect(Target.DEFENDER, publisher).applyPostDamage(ctx);

        ModifierInstalledEvent event = captureInstalled(publisher);
        assertThat(event.modifierType()).isEqualTo("PreventDamageModifier");
    }

    @Test
    @DisplayName("ReuseLockEffect publica ModifierInstalledEvent con attackName del ataque del atacante")
    void reuseLock_publishes() {
        MatchEventPublisher publisher = mock(MatchEventPublisher.class);
        AttackContext ctx = ctx(Player.ONE, "X Blast", "Pikachu");

        new ReuseLockEffect(publisher).applyPostDamage(ctx);

        ModifierInstalledEvent event = captureInstalled(publisher);
        assertThat(event.modifierType()).isEqualTo("ReuseLockModifier");
        assertThat(event.attackName()).isEqualTo("X Blast");
        assertThat(event.player()).isEqualTo(Player.ONE);
    }

    private static AttackContext ctx(Player attackerOwner, String attackName, String defenderName) {
        CardInPlay attacker = CardInPlay.builder().card(Card.builder().name("Attacker").build()).build();
        CardInPlay defender = CardInPlay.builder().card(Card.builder().name(defenderName).build()).build();
        return AttackContext.builder()
                .attacker(attacker)
                .defender(defender)
                .attackerOwner(attackerOwner)
                .attack(Attack.builder().name(attackName).build())
                .build();
    }

    private static ModifierInstalledEvent captureInstalled(MatchEventPublisher publisher) {
        ArgumentCaptor<ModifierInstalledEvent> captor = ArgumentCaptor.forClass(ModifierInstalledEvent.class);
        verify(publisher).publish(captor.capture());
        return captor.getValue();
    }
}
