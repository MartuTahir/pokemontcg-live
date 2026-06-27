package ar.edu.utn.frc.tup.piii.engine.effect;

import static org.assertj.core.api.Assertions.assertThat;

import ar.edu.utn.frc.tup.piii.engine.damage.AttackContext;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.CardType;
import ar.edu.utn.frc.tup.piii.engine.model.card.ElementType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class DeckSearchEffectTest {

    // ── Happy path ────────────────────────────────────────────────────────────

    @Test
    @DisplayName("applyPostDamage pone el spec en el contexto")
    void setsSpecInContext() {
        DeckSearchSpec spec = new DeckSearchSpec(3, CardFilter.any(), SearchDestination.HAND);
        AttackContext ctx = AttackContext.builder()
                .attacker(pokemon()).defender(pokemon()).build();

        new DeckSearchEffect(spec).applyPostDamage(ctx);

        assertThat(ctx.getPendingDeckSearch()).isSameAs(spec);
    }

    @Test
    @DisplayName("spec con filtro byName se propaga tal cual")
    void byNameSpecPropagated() {
        DeckSearchSpec spec = new DeckSearchSpec(3, CardFilter.byName("Frogadier"),
                SearchDestination.BENCH);
        AttackContext ctx = AttackContext.builder()
                .attacker(pokemon()).defender(pokemon()).build();

        new DeckSearchEffect(spec).applyPostDamage(ctx);

        assertThat(ctx.getPendingDeckSearch()).isSameAs(spec);
        assertThat(ctx.getPendingDeckSearch().maxCount()).isEqualTo(3);
        assertThat(ctx.getPendingDeckSearch().destination()).isEqualTo(SearchDestination.BENCH);
    }

    @Test
    @DisplayName("applySelections y applyCancelModifiers no tocan pendingDeckSearch")
    void otherHooks_doNotSetSearch() {
        DeckSearchSpec spec = new DeckSearchSpec(1, CardFilter.any(), SearchDestination.HAND);
        AttackContext ctx = AttackContext.builder()
                .attacker(pokemon()).defender(pokemon()).build();
        DeckSearchEffect effect = new DeckSearchEffect(spec);

        effect.applySelections(ctx);
        effect.applyCancelModifiers(ctx);

        assertThat(ctx.getPendingDeckSearch()).isNull();
    }

    // ── CardFilter ────────────────────────────────────────────────────────────

    @Test
    @DisplayName("CardFilter.any() acepta cualquier carta")
    void anyFilterMatchesAll() {
        CardFilter filter = CardFilter.any();
        assertThat(filter.matches(energy(ElementType.FIRE))).isTrue();
        assertThat(filter.matches(basicPokemon("Frogadier"))).isTrue();
    }

    @Test
    @DisplayName("CardFilter.byName() acepta solo el nombre exacto")
    void byNameFilterMatchesExactly() {
        CardFilter filter = CardFilter.byName("Frogadier");
        assertThat(filter.matches(basicPokemon("Frogadier"))).isTrue();
        assertThat(filter.matches(basicPokemon("Froakie"))).isFalse();
    }

    @Test
    @DisplayName("CardFilter.byBasicEnergyType() acepta solo energía básica del tipo correcto")
    void byBasicEnergyTypeFilter() {
        CardFilter filter = CardFilter.byBasicEnergyType(ElementType.FAIRY);
        assertThat(filter.matches(energy(ElementType.FAIRY))).isTrue();
        assertThat(filter.matches(energy(ElementType.FIRE))).isFalse();
        assertThat(filter.matches(basicPokemon("Xerneas"))).isFalse();
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private static CardInPlay pokemon() {
        return CardInPlay.builder().card(Card.builder().hp(100).build()).build();
    }

    private static Card basicPokemon(String name) {
        return Card.builder().name(name).type(CardType.POKEMON_BASICO).hp(60).build();
    }

    private static Card energy(ElementType type) {
        return Card.builder()
                .id(type.name().toLowerCase() + "-energy")
                .name(type.name() + " Energy")
                .type(CardType.ENERGIA_BASICA)
                .elementType(type)
                .build();
    }
}
