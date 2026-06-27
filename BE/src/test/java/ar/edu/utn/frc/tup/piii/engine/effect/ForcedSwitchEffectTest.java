package ar.edu.utn.frc.tup.piii.engine.effect;

import static org.assertj.core.api.Assertions.assertThat;

import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ForcedSwitchEffectTest {

    // ── Happy path ────────────────────────────────────────────────────────────

    @Test
    @DisplayName("oponente tiene banca — needsForcedSwitch se activa")
    void oppHasBench_setsFlag() {
        AttackContext ctx = context(List.of(pokemon()));

        new ForcedSwitchEffect().applyPostDamage(ctx);

        assertThat(ctx.isNeedsForcedSwitch()).isTrue();
    }

    @Test
    @DisplayName("múltiples slots de banca — flag se activa igual")
    void multipleBenchSlots_flagSet() {
        AttackContext ctx = context(List.of(pokemon(), pokemon()));

        new ForcedSwitchEffect().applyPostDamage(ctx);

        assertThat(ctx.isNeedsForcedSwitch()).isTrue();
    }

    // ── Edge / defensive cases ────────────────────────────────────────────────

    @Test
    @DisplayName("banca vacía (lista vacía) — no-op")
    void emptyOppBench_noFlag() {
        AttackContext ctx = context(List.of());

        new ForcedSwitchEffect().applyPostDamage(ctx);

        assertThat(ctx.isNeedsForcedSwitch()).isFalse();
    }

    @Test
    @DisplayName("banca con solo slots null — no-op")
    void allNullSlots_noFlag() {
        AttackContext ctx = context(Arrays.asList(null, null));

        new ForcedSwitchEffect().applyPostDamage(ctx);

        assertThat(ctx.isNeedsForcedSwitch()).isFalse();
    }

    @Test
    @DisplayName("mezcla de null y Pokémon real — flag se activa")
    void mixedBench_flagSet() {
        AttackContext ctx = context(Arrays.asList(null, pokemon()));

        new ForcedSwitchEffect().applyPostDamage(ctx);

        assertThat(ctx.isNeedsForcedSwitch()).isTrue();
    }

    @Test
    @DisplayName("applySelections y applyCancelModifiers son no-op")
    void otherHooks_areNoOp() {
        AttackContext ctx = context(List.of(pokemon()));

        ForcedSwitchEffect effect = new ForcedSwitchEffect();
        effect.applySelections(ctx);
        effect.applyCancelModifiers(ctx);

        assertThat(ctx.isNeedsForcedSwitch()).isFalse();
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private static CardInPlay pokemon() {
        return CardInPlay.builder().card(Card.builder().hp(100).build()).build();
    }

    private static AttackContext context(List<CardInPlay> oppBench) {
        return AttackContext.builder()
                .attacker(pokemon())
                .defender(pokemon())
                .oppBench(new ArrayList<>(oppBench))
                .build();
    }
}
