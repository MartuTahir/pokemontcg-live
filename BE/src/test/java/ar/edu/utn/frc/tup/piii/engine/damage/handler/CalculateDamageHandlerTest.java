package ar.edu.utn.frc.tup.piii.engine.damage.handler;

import static org.assertj.core.api.Assertions.assertThat;

import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Attack;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.ElementType;
import ar.edu.utn.frc.tup.piii.engine.effect.ability.passive.PassiveAbilityRegistry;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.model.state.StadiumInPlay;
import java.util.List;
import java.util.Map;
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
        handler = new CalculateDamageHandler(new PassiveAbilityRegistry(Map.of()));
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

    // --- conditional attack bonus (#466) ---------------------------------

    @Test
    @DisplayName("#466 extraBaseDamage — se suma a la base sin debilidad ni resistencia")
    void handle_whenExtraBaseDamageSet_addsItToBase() {
        AttackContext ctx = neutralContext(30);
        ctx.setExtraBaseDamage(30);

        handler.handle(ctx);

        assertThat(ctx.getDamage()).isEqualTo(60);
    }

    @Test
    @DisplayName("#466 extraBaseDamage — el bono se duplica junto con la base cuando hay debilidad")
    void handle_whenExtraBaseDamageAndWeakness_doublesBaseAndBonusTogether() {
        AttackContext ctx = matchupContext(50, ElementType.FIRE, ElementType.FIRE, null);
        ctx.setExtraBaseDamage(20);

        handler.handle(ctx);

        // (50 + 20) * 2 = 140
        assertThat(ctx.getDamage()).isEqualTo(140);
    }

    @Test
    @DisplayName("#466 extraBaseDamage — se aplica antes de la resistencia (− 20)")
    void handle_whenExtraBaseDamageAndResistance_subtractsAfterBonus() {
        AttackContext ctx = matchupContext(30, ElementType.FIRE, null, ElementType.FIRE);
        ctx.setExtraBaseDamage(20);

        handler.handle(ctx);

        // (30 + 20) − 20 = 30
        assertThat(ctx.getDamage()).isEqualTo(30);
    }

    @Test
    @DisplayName("#466 extraBaseDamage — sin bono (0) el daño es la base impresa")
    void handle_whenExtraBaseDamageIsZero_keepsBaseDamage() {
        AttackContext ctx = neutralContext(40);

        handler.handle(ctx);

        assertThat(ctx.getDamage()).isEqualTo(40);
    }

    // --- passive Trainer effects (#119) ----------------------------------

    @Test
    @DisplayName("#119 Muscle Band — atacante con xy1-121 suma +20 al daño base antes de debilidad")
    void handle_whenAttackerHasMuscleBand_addsTwentyBeforeWeakness() {
        AttackContext ctx = matchupContext(30, ElementType.FIRE, ElementType.FIRE, null);
        ctx.getAttacker().setAttachedTool(toolCard("xy1-121"));

        handler.handle(ctx);

        // (30 + 20) * 2 = 100
        assertThat(ctx.getDamage()).isEqualTo(100);
    }

    @Test
    @DisplayName("#119 Muscle Band — ataque efecto-only (base null) NO recibe el +20")
    void handle_whenAttackerHasMuscleBandOnEffectOnlyAttack_doesNotAddBonus() {
        AttackContext ctx = matchupContext(null, ElementType.FIRE, ElementType.FIRE, null);
        ctx.getAttacker().setAttachedTool(toolCard("xy1-121"));

        handler.handle(ctx);

        assertThat(ctx.getDamage()).isZero();
    }

    @Test
    @DisplayName("#119 Muscle Band — Herramienta distinta de xy1-121 no aplica el +20")
    void handle_whenAttackerToolIsNotMuscleBand_doesNotAddBonus() {
        AttackContext ctx = neutralContext(30);
        ctx.getAttacker().setAttachedTool(toolCard("xy1-999"));

        handler.handle(ctx);

        assertThat(ctx.getDamage()).isEqualTo(30);
    }

    @Test
    @DisplayName("#119 Hard Charm — defensor con xy1-119 resta 20 al final, después de debilidad")
    void handle_whenDefenderHasHardCharm_subtractsTwentyAfterWeakness() {
        AttackContext ctx = matchupContext(50, ElementType.FIRE, ElementType.FIRE, null);
        ctx.getDefender().setAttachedTool(toolCard("xy1-119"));

        handler.handle(ctx);

        // 50 * 2 = 100, − 20 Hard Charm = 80
        assertThat(ctx.getDamage()).isEqualTo(80);
    }

    @Test
    @DisplayName("#119 Hard Charm — no puede dejar el daño negativo (piso 0)")
    void handle_whenHardCharmWouldDriveDamageNegative_clampsAtZero() {
        AttackContext ctx = neutralContext(10);
        ctx.getDefender().setAttachedTool(toolCard("xy1-119"));

        handler.handle(ctx);

        assertThat(ctx.getDamage()).isZero();
    }

    @Test
    @DisplayName("#119 Hard Charm — ataque efecto-only (base null) NO resta 20")
    void handle_whenDefenderHasHardCharmOnEffectOnlyAttack_doesNotSubtract() {
        AttackContext ctx = matchupContext(null, ElementType.FIRE, null, null);
        ctx.getDefender().setAttachedTool(toolCard("xy1-119"));

        handler.handle(ctx);

        assertThat(ctx.getDamage()).isZero();
    }

    @Test
    @DisplayName("#119 Shadow Circle — defensor con Energía Oscuridad cancela ×2 si el Estadio es xy1-126")
    void handle_whenShadowCircleAndDefenderHasDarknessEnergy_skipsWeakness() {
        AttackContext ctx = matchupContext(50, ElementType.FIRE, ElementType.FIRE, null);
        ctx.getDefender().setAttachedEnergies(List.of(energyCard(ElementType.DARKNESS)));
        ctx.setActiveStadium(stadium("xy1-126"));

        handler.handle(ctx);

        assertThat(ctx.getDamage()).isEqualTo(50);
    }

    @Test
    @DisplayName("#119 Shadow Circle — sin Energía Oscuridad en el defensor, la debilidad sigue aplicando")
    void handle_whenShadowCircleButDefenderHasNoDarknessEnergy_keepsWeakness() {
        AttackContext ctx = matchupContext(50, ElementType.FIRE, ElementType.FIRE, null);
        ctx.getDefender().setAttachedEnergies(List.of(energyCard(ElementType.FIRE)));
        ctx.setActiveStadium(stadium("xy1-126"));

        handler.handle(ctx);

        assertThat(ctx.getDamage()).isEqualTo(100);
    }

    @Test
    @DisplayName("#119 Shadow Circle — Estadio distinto de xy1-126 no cancela debilidad aunque haya Oscuridad")
    void handle_whenStadiumIsNotShadowCircle_doesNotCancelWeakness() {
        AttackContext ctx = matchupContext(50, ElementType.FIRE, ElementType.FIRE, null);
        ctx.getDefender().setAttachedEnergies(List.of(energyCard(ElementType.DARKNESS)));
        ctx.setActiveStadium(stadium("xy1-117"));

        handler.handle(ctx);

        assertThat(ctx.getDamage()).isEqualTo(100);
    }

    @Test
    @DisplayName("#119 Shadow Circle — sin Estadio en juego, la debilidad aplica normal")
    void handle_whenNoStadium_keepsWeakness() {
        AttackContext ctx = matchupContext(50, ElementType.FIRE, ElementType.FIRE, null);
        ctx.getDefender().setAttachedEnergies(List.of(energyCard(ElementType.DARKNESS)));

        handler.handle(ctx);

        assertThat(ctx.getDamage()).isEqualTo(100);
    }

    // --- cancel weakness/resistance (#469) -------------------------------

    @Test
    @DisplayName("#469 — weaknessCancelled: defensor débil pero el flag saltea el ×2")
    void handle_whenWeaknessCancelled_skipsDoubling() {
        AttackContext ctx = matchupContext(50, ElementType.FIRE, ElementType.FIRE, null);
        ctx.setWeaknessCancelled(true);

        handler.handle(ctx);

        assertThat(ctx.getDamage()).isEqualTo(50);
    }

    @Test
    @DisplayName("#469 — resistanceCancelled: defensor resiste pero el flag saltea el −20")
    void handle_whenResistanceCancelled_skipsReduction() {
        AttackContext ctx = matchupContext(30, ElementType.FIRE, null, ElementType.FIRE);
        ctx.setResistanceCancelled(true);

        handler.handle(ctx);

        assertThat(ctx.getDamage()).isEqualTo(30);
    }

    @Test
    @DisplayName("#469 — allDefenderEffectsCancelled saltea debilidad y resistencia juntas")
    void handle_whenAllDefenderEffectsCancelled_skipsWeaknessAndResistance() {
        AttackContext ctx = matchupContext(50, ElementType.FIRE, ElementType.FIRE, ElementType.FIRE);
        ctx.setAllDefenderEffectsCancelled(true);

        handler.handle(ctx);

        // sin cancelar: 50×2 −20 = 80; con allCancelled queda 50.
        assertThat(ctx.getDamage()).isEqualTo(50);
    }

    @Test
    @DisplayName("#469 — allDefenderEffectsCancelled también saltea el Hard Charm del defensor")
    void handle_whenAllDefenderEffectsCancelled_skipsHardCharm() {
        AttackContext ctx = neutralContext(50);
        ctx.getDefender().setAttachedTool(toolCard("xy1-119"));
        ctx.setAllDefenderEffectsCancelled(true);

        handler.handle(ctx);

        // sin cancelar: 50 −20 Hard Charm = 30; con allCancelled queda 50.
        assertThat(ctx.getDamage()).isEqualTo(50);
    }

    @Test
    @DisplayName("#469 — weaknessCancelled NO afecta la resistencia (sigue restando −20)")
    void handle_whenOnlyWeaknessCancelled_resistanceStillApplies() {
        AttackContext ctx = matchupContext(30, ElementType.FIRE, ElementType.FIRE, ElementType.FIRE);
        ctx.setWeaknessCancelled(true);

        handler.handle(ctx);

        // weakness cancelada (sin ×2), resistencia sigue: 30 −20 = 10.
        assertThat(ctx.getDamage()).isEqualTo(10);
    }

    // --- turn-spanning modifiers (#470) ---------------------------------

    @Test
    @DisplayName("#470 ParryOnAttack — heads short-circuits to 0")
    void handle_whenDefenderHasParryOnAttackAndHeads_setsZeroDamage() {
        AttackContext ctx = neutralContext(50);
        // Coin flipper returns true (heads)
        ctx.getDefender().addModifier(new ar.edu.utn.frc.tup.piii.engine.modifier.ParryOnAttackModifier(() -> true, Player.ONE, 1));

        handler.handle(ctx);

        assertThat(ctx.getDamage()).isZero();
    }

    @Test
    @DisplayName("#470 ParryOnAttack — tails falls through")
    void handle_whenDefenderHasParryOnAttackAndTails_keepsDamage() {
        AttackContext ctx = neutralContext(50);
        // Coin flipper returns false (tails)
        ctx.getDefender().addModifier(new ar.edu.utn.frc.tup.piii.engine.modifier.ParryOnAttackModifier(() -> false, Player.ONE, 1));

        handler.handle(ctx);

        assertThat(ctx.getDamage()).isEqualTo(50);
    }

    @Test
    @DisplayName("#470 PreventDamage — blocks all incoming damage")
    void handle_whenDefenderHasPreventDamage_setsZeroDamage() {
        AttackContext ctx = neutralContext(50);
        ctx.getDefender().addModifier(new ar.edu.utn.frc.tup.piii.engine.modifier.PreventDamageModifier(Player.ONE, 1));

        handler.handle(ctx);

        assertThat(ctx.getDamage()).isZero();
    }

    @Test
    @DisplayName("#470 DamageReduction — reduces damage and is floored at 0")
    void handle_whenDefenderHasDamageReduction_reducesAndClampsAtZero() {
        // Case 1: Reduction less than damage
        AttackContext ctx1 = neutralContext(50);
        ctx1.getDefender().addModifier(new ar.edu.utn.frc.tup.piii.engine.modifier.DamageReductionModifier(30, Player.ONE, 1));
        handler.handle(ctx1);
        assertThat(ctx1.getDamage()).isEqualTo(20);

        // Case 2: Reduction greater than damage (clamping at 0)
        AttackContext ctx2 = neutralContext(20);
        ctx2.getDefender().addModifier(new ar.edu.utn.frc.tup.piii.engine.modifier.DamageReductionModifier(30, Player.ONE, 1));
        handler.handle(ctx2);
        assertThat(ctx2.getDamage()).isZero();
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

    private Card toolCard(String id) {
        return Card.builder().id(id).build();
    }

    private Card energyCard(ElementType element) {
        return Card.builder().elementType(element).build();
    }

    private StadiumInPlay stadium(String id) {
        return StadiumInPlay.builder()
                .card(Card.builder().id(id).build())
                .owner(Player.ONE)
                .build();
    }
}
