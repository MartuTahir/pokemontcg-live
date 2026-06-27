package ar.edu.utn.frc.tup.piii.engine.effect.ability.passive;

import static org.assertj.core.api.Assertions.assertThat;

import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.CardType;
import ar.edu.utn.frc.tup.piii.engine.model.card.ElementType;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import ar.edu.utn.frc.tup.piii.engine.model.status.StatusCondition;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Slurpuff (xy1-95) — Sweet Veil: Pokémon with Fairy Energy attached are
 * immune to Special Conditions; existing conditions are swept on entry/attach.
 */
class SweetVeilHookTest {

    private final SweetVeilHook hook = new SweetVeilHook();

    @Test
    @DisplayName("blocksConditionOn — target with Fairy energy → blocks condition")
    void blocksConditionOn_hasFairyEnergy_returnsTrue() {
        CardInPlay target = pokemonWithFairy("Sylveon");
        PassiveContext ctx = PassiveContext.builder().build();

        assertThat(hook.blocksConditionOn(ctx, target, StatusCondition.PARALIZADO)).isTrue();
    }

    @Test
    @DisplayName("blocksConditionOn — target without Fairy energy → does not block")
    void blocksConditionOn_noFairyEnergy_returnsFalse() {
        CardInPlay target = pokemon("Pikachu");
        PassiveContext ctx = PassiveContext.builder().build();

        assertThat(hook.blocksConditionOn(ctx, target, StatusCondition.PARALIZADO)).isFalse();
    }

    @Test
    @DisplayName("onEnterPlay — sweeps conditions from owner Pokémon that have Fairy energy")
    void onEnterPlay_sweepsConditionsFromFairyPokemon() {
        CardInPlay active = pokemonWithFairy("Gardevoir");
        active.getConditions().add(StatusCondition.PARALIZADO);
        PlayerState ownerSide = playerSide(active, List.of());
        PassiveContext ctx = PassiveContext.builder().attackerSide(ownerSide).build();

        hook.onEnterPlay(ctx, slurpuff());

        assertThat(active.getConditions()).isEmpty();
    }

    @Test
    @DisplayName("onEnterPlay — does NOT sweep conditions from Pokémon without Fairy energy")
    void onEnterPlay_doesNotSweepPokemonWithoutFairy() {
        CardInPlay active = pokemon("Mewtwo");
        active.getConditions().add(StatusCondition.ENVENENADO);
        PlayerState ownerSide = playerSide(active, List.of());
        PassiveContext ctx = PassiveContext.builder().attackerSide(ownerSide).build();

        hook.onEnterPlay(ctx, slurpuff());

        assertThat(active.getConditions()).containsExactly(StatusCondition.ENVENENADO);
    }

    @Test
    @DisplayName("onEnergyAttached — Fairy energy attached to conditioned Pokémon clears conditions")
    void onEnergyAttached_fairyEnergyAttached_clearsConditions() {
        CardInPlay target = pokemonWithFairy("Snubbull");
        target.getConditions().add(StatusCondition.QUEMADO);
        PassiveContext ctx = PassiveContext.builder().build();

        hook.onEnergyAttached(ctx, target);

        assertThat(target.getConditions()).isEmpty();
    }

    @Test
    @DisplayName("onEnergyAttached — non-Fairy energy → conditions are untouched")
    void onEnergyAttached_nonFairyEnergy_conditionsUntouched() {
        CardInPlay target = pokemon("Pikachu");
        target.getAttachedEnergies().add(energyCard(ElementType.LIGHTNING));
        target.getConditions().add(StatusCondition.PARALIZADO);
        PassiveContext ctx = PassiveContext.builder().build();

        hook.onEnergyAttached(ctx, target);

        assertThat(target.getConditions()).containsExactly(StatusCondition.PARALIZADO);
    }

    // -------------------------------------------------------------------------

    private static CardInPlay slurpuff() {
        return CardInPlay.builder()
                .card(Card.builder().id("xy1-95").name("Slurpuff").type(CardType.POKEMON_BASICO).build())
                .build();
    }

    private static CardInPlay pokemon(String name) {
        return CardInPlay.builder()
                .card(Card.builder().id("test-x").name(name).type(CardType.POKEMON_BASICO).build())
                .build();
    }

    private static CardInPlay pokemonWithFairy(String name) {
        CardInPlay card = pokemon(name);
        card.getAttachedEnergies().add(energyCard(ElementType.FAIRY));
        return card;
    }

    private static Card energyCard(ElementType type) {
        return Card.builder()
                .id("energy-" + type.name().toLowerCase())
                .name(type.name() + " Energy")
                .type(CardType.ENERGIA_BASICA)
                .elementType(type)
                .build();
    }

    private static PlayerState playerSide(CardInPlay active, List<CardInPlay> bench) {
        PlayerState ps = new PlayerState();
        ps.setActivePokemon(active);
        ps.setBench(new ArrayList<>(bench));
        return ps;
    }
}
