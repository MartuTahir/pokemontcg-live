package ar.edu.utn.frc.tup.piii.engine.effect;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.CardType;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import ar.edu.utn.frc.tup.piii.engine.status.CoinFlipper;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class RandomHandDiscardEffectTest {

    // ── Happy path ────────────────────────────────────────────────────────────

    @Test
    @DisplayName("todas caras (3/3) — 3 cartas descartadas de la mano")
    void allHeads_discardsThreeCards() {
        CoinFlipper coins = alwaysHeads();
        PlayerState defender = defenderWithHand(card("A"), card("B"), card("C"), card("D"));

        effect(3, coins, fixedRng(0)).applyPostDamage(ctx(defender));

        assertThat(defender.getHand()).hasSize(1);
        assertThat(defender.getDiscardPile()).hasSize(3);
    }

    @Test
    @DisplayName("todas colas (0/3) — mano sin cambios")
    void allTails_noDiscard() {
        CoinFlipper coins = alwaysTails();
        PlayerState defender = defenderWithHand(card("A"), card("B"));

        effect(3, coins, fixedRng(0)).applyPostDamage(ctx(defender));

        assertThat(defender.getHand()).hasSize(2);
        assertThat(defender.getDiscardPile()).isEmpty();
    }

    @Test
    @DisplayName("una cara (1/3) — una carta descartada")
    void oneHead_discardsOneCard() {
        CoinFlipper coins = mock(CoinFlipper.class);
        when(coins.flip()).thenReturn(true, false, false);
        PlayerState defender = defenderWithHand(card("A"), card("B"), card("C"));

        effect(3, coins, fixedRng(0)).applyPostDamage(ctx(defender));

        assertThat(defender.getHand()).hasSize(2);
        assertThat(defender.getDiscardPile()).hasSize(1);
    }

    // ── Edge cases ────────────────────────────────────────────────────────────

    @Test
    @DisplayName("mano vacía — no lanza excepción aunque haya caras")
    void emptyHand_noException() {
        CoinFlipper coins = alwaysHeads();
        PlayerState defender = defenderWithHand();

        effect(3, coins, fixedRng(0)).applyPostDamage(ctx(defender));

        assertThat(defender.getHand()).isEmpty();
        assertThat(defender.getDiscardPile()).isEmpty();
    }

    @Test
    @DisplayName("mano con 1 carta y 3 caras — solo se descarta 1")
    void handSmallerThanHeads_clampsToHandSize() {
        CoinFlipper coins = alwaysHeads();
        PlayerState defender = defenderWithHand(card("A"));

        effect(3, coins, fixedRng(0)).applyPostDamage(ctx(defender));

        assertThat(defender.getHand()).isEmpty();
        assertThat(defender.getDiscardPile()).hasSize(1);
    }

    @Test
    @DisplayName("defenderSide null — no-op sin excepción")
    void nullDefenderSide_noOp() {
        CoinFlipper coins = alwaysHeads();
        AttackContext ctx = AttackContext.builder()
                .attacker(pokemon()).defender(pokemon())
                .defenderSide(null)
                .build();

        effect(3, coins, fixedRng(0)).applyPostDamage(ctx);
    }

    @Test
    @DisplayName("applySelections y applyCancelModifiers son no-op")
    void otherHooks_doNotDiscard() {
        CoinFlipper coins = alwaysHeads();
        PlayerState defender = defenderWithHand(card("A"), card("B"));
        AttackContext ctx = ctx(defender);

        RandomHandDiscardEffect effect = effect(3, coins, fixedRng(0));
        effect.applySelections(ctx);
        effect.applyCancelModifiers(ctx);

        assertThat(defender.getHand()).hasSize(2);
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private static RandomHandDiscardEffect effect(int coins, CoinFlipper flipper, Random rng) {
        return new RandomHandDiscardEffect(coins, flipper, rng);
    }

    private static AttackContext ctx(PlayerState defenderSide) {
        return AttackContext.builder()
                .attacker(pokemon()).defender(pokemon())
                .defenderSide(defenderSide)
                .build();
    }

    private static PlayerState defenderWithHand(Card... cards) {
        PlayerState ps = new PlayerState();
        ps.getHand().addAll(List.of(cards));
        return ps;
    }

    private static Card card(String name) {
        return Card.builder().name(name).type(CardType.ENTRENADOR_OBJETO).build();
    }

    private static CardInPlay pokemon() {
        return CardInPlay.builder().card(Card.builder().hp(100).build()).build();
    }

    private static CoinFlipper alwaysHeads() {
        CoinFlipper c = mock(CoinFlipper.class);
        when(c.flip()).thenReturn(true);
        return c;
    }

    private static CoinFlipper alwaysTails() {
        CoinFlipper c = mock(CoinFlipper.class);
        when(c.flip()).thenReturn(false);
        return c;
    }

    /** Returns a Random that always picks index 0 from the hand. */
    private static Random fixedRng(int alwaysIndex) {
        Random rng = mock(Random.class);
        when(rng.nextInt(org.mockito.ArgumentMatchers.anyInt())).thenReturn(alwaysIndex);
        return rng;
    }
}
