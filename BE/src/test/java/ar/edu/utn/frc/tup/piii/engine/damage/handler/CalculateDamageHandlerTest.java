package ar.edu.utn.frc.tup.piii.engine.damage.handler;

import static org.assertj.core.api.Assertions.assertThat;

import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Attack;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.ElementType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Exercises step 6 of RF-01c: base damage → attacker mods → x2 weakness →
 * -20 resistance → defender mods → multiple of 10. Each test starts from a
 * neutral matchup and tweaks exactly one input so the asserted damage is
 * unambiguous.
 */
class CalculateDamageHandlerTest {

    private CalculateDamageHandler handler;

    @BeforeEach
    void setUp() {
        handler = new CalculateDamageHandler();
    }

    @Test
    @DisplayName("RF-01c step 6 — ataque solo-efecto (baseDamage null) → damage 0, no aborta")
    void handle_whenBaseDamageIsNull_setsZeroAndKeepsChainAlive() {
        AttackContext ctx = neutralContext(null);

        handler.handle(ctx);

        assertThat(ctx.getDamage()).isZero();
        assertThat(ctx.isAborted()).isFalse();
    }

    @Test
    @DisplayName("RF-01c step 6 — sin debilidad ni resistencia → damage = baseDamage")
    void handle_whenNoWeaknessOrResistance_keepsBaseDamage() {
        AttackContext ctx = neutralContext(30);

        handler.handle(ctx);

        assertThat(ctx.getDamage()).isEqualTo(30);
    }

    @Test
    @DisplayName("RF-01c step 6 — defensor débil al tipo del atacante → damage x2")
    void handle_whenDefenderIsWeakToAttackerType_doublesDamage() {
        AttackContext ctx = matchupContext(50, ElementType.FIRE, ElementType.FIRE, null);

        handler.handle(ctx);

        assertThat(ctx.getDamage()).isEqualTo(100);
    }

    @Test
    @DisplayName("RF-01c step 6 — defensor resiste el tipo del atacante → damage − 20")
    void handle_whenDefenderResistsAttackerType_subtractsTwenty() {
        AttackContext ctx = matchupContext(30, ElementType.FIRE, null, ElementType.FIRE);

        handler.handle(ctx);

        assertThat(ctx.getDamage()).isEqualTo(10);
    }

    @Test
    @DisplayName("RF-01c step 6 — resistencia no puede dejar daño negativo → piso a 0")
    void handle_whenResistanceWouldDriveDamageNegative_clampsAtZero() {
        AttackContext ctx = matchupContext(10, ElementType.FIRE, null, ElementType.FIRE);

        handler.handle(ctx);

        assertThat(ctx.getDamage()).isZero();
    }

    @Test
    @DisplayName("RF-01c step 6 — debilidad y resistencia juntas: primero x2, después − 20")
    void handle_whenWeaknessAndResistanceApply_doublesFirstThenSubtracts() {
        AttackContext ctx = matchupContext(50, ElementType.FIRE, ElementType.FIRE, ElementType.FIRE);

        handler.handle(ctx);

        assertThat(ctx.getDamage()).isEqualTo(80);
    }

    @Test
    @DisplayName("RF-01c step 6 — el daño final se trunca al múltiplo de 10 más cercano por abajo")
    void handle_whenDamageIsNotMultipleOfTen_truncatesDownToTen() {
        AttackContext ctx = matchupContext(25, ElementType.FIRE, null, null);

        handler.handle(ctx);

        assertThat(ctx.getDamage()).isEqualTo(20);
    }

    // --- helpers ---------------------------------------------------------

    /** Attacker Fire vs defender with no weakness and no resistance. */
    private AttackContext neutralContext(Integer baseDamage) {
        return matchupContext(baseDamage, ElementType.FIRE, null, null);
    }

    /** Attacker of {@code attackerType} vs defender with given weakness/resistance. */
    private AttackContext matchupContext(
            Integer baseDamage, ElementType attackerType,
            ElementType defenderWeakness, ElementType defenderResistance) {
        Attack attack = Attack.builder().name("Test").baseDamage(baseDamage).build();
        CardInPlay attacker = CardInPlay.builder().card(pokemon(attackerType, null, null)).build();
        CardInPlay defender =
                CardInPlay.builder().card(pokemon(ElementType.WATER, defenderWeakness, defenderResistance)).build();
        return AttackContext.builder().attacker(attacker).defender(defender).attack(attack).build();
    }

    private Card pokemon(ElementType type, ElementType weakness, ElementType resistance) {
        return Card.builder()
                .elementType(type)
                .weaknessType(weakness)
                .resistanceType(resistance)
                .build();
    }
}
