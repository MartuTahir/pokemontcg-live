package ar.edu.utn.frc.tup.piii.engine.effect.ability.passive;

import static org.assertj.core.api.Assertions.assertThat;

import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Ability;
import ar.edu.utn.frc.tup.piii.engine.model.card.AbilityType;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.CardType;
import ar.edu.utn.frc.tup.piii.engine.model.card.ElementType;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import ar.edu.utn.frc.tup.piii.engine.model.status.StatusCondition;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * End-to-end scenarios for the passive ability registry wired with all 5 XY1
 * hooks (#506). Each test builds a {@link PassiveAbilityRegistry} exactly as
 * {@code GameEngineConfig} would and fires the relevant registry method,
 * asserting the observable game effect (counters placed, damage reduced,
 * conditions blocked/cleared).
 */
class PassiveAbilityBehaviorIntegrationTest {

    private static final PassiveAbilityRegistry REGISTRY = new PassiveAbilityRegistry(Map.of(
            SpikyShieldHook.ABILITY_NAME,  new SpikyShieldHook(),
            DestinyBurstHook.ABILITY_NAME, new DestinyBurstHook(),
            FurCoatHook.ABILITY_NAME,      new FurCoatHook(),
            ForestsCurseHook.ABILITY_NAME, new ForestsCurseHook(),
            SweetVeilHook.ABILITY_NAME,    new SweetVeilHook()
    ));

    // ── Chesnaught (xy1-14): Spiky Shield ─────────────────────────────────────

    @Test
    @DisplayName("IT-1: Spiky Shield — 3 counters placed on attacker via registry")
    void spikyShield_placesCountersOnAttacker_viaRegistry() {
        CardInPlay attacker = pokemon("Pikachu", null);
        CardInPlay chesnaught = pokemon("Chesnaught", SpikyShieldHook.ABILITY_NAME);
        PassiveContext ctx = PassiveContext.builder()
                .attacker(attacker)
                .defender(chesnaught)
                .damageApplied(30)
                .build();

        REGISTRY.fireOnDefenderTookDamage(ctx, chesnaught);

        assertThat(attacker.getDamageCounters()).isEqualTo(3);
    }

    // ── Voltorb (xy1-44): Destiny Burst ───────────────────────────────────────

    @Test
    @DisplayName("IT-2: Destiny Burst — heads when KO'd places 5 counters on attacker via registry")
    void destinyBurst_headsWhenKnockedOut_placesCounters_viaRegistry() {
        CardInPlay attacker = pokemon("Charizard", null);
        CardInPlay voltorb = pokemon("Voltorb", DestinyBurstHook.ABILITY_NAME);
        PassiveContext ctx = PassiveContext.builder()
                .attacker(attacker)
                .defender(voltorb)
                .damageApplied(60)
                .wasKnockedOut(true)
                .coinFlipper(() -> true)
                .build();

        REGISTRY.fireOnDefenderTookDamage(ctx, voltorb);

        assertThat(attacker.getDamageCounters()).isEqualTo(5);
    }

    // ── Furfrou (xy1-114): Fur Coat ───────────────────────────────────────────

    @Test
    @DisplayName("IT-3: Fur Coat — incoming damage reduced by 20 via registry")
    void furCoat_reducesIncomingDamageBy20_viaRegistry() {
        CardInPlay furfrou = pokemon("Furfrou", FurCoatHook.ABILITY_NAME);
        PassiveContext ctx = PassiveContext.builder()
                .defender(furfrou)
                .build();

        int result = REGISTRY.adjustIncomingDamage(ctx, furfrou, 60);

        assertThat(result).isEqualTo(40);
    }

    // ── Trevenant (xy1-55): Forest's Curse ────────────────────────────────────

    @Test
    @DisplayName("IT-4: Forest's Curse — blocksOpponentItem returns true via registry when Active")
    void forestsCurse_blocksOpponentItem_viaRegistry() {
        CardInPlay trevenant = pokemon("Trevenant", ForestsCurseHook.ABILITY_NAME);
        PassiveContext ctx = PassiveContext.builder()
                .defender(trevenant)
                .build();

        assertThat(REGISTRY.blocksOpponentItem(ctx, trevenant)).isTrue();
    }

    // ── Slurpuff (xy1-95): Sweet Veil ─────────────────────────────────────────

    @Test
    @DisplayName("IT-5: Sweet Veil — condition blocked on Fairy-energy Pokémon via registry")
    void sweetVeil_blocksConditionOnFairyPokemon_viaRegistry() {
        CardInPlay slurpuff = pokemon("Slurpuff", SweetVeilHook.ABILITY_NAME);
        CardInPlay gardevoir = pokemonWithFairy("Gardevoir");
        // Slurpuff must be in play (active or bench) for the hook to be found by hooksForSide
        PlayerState ownerSide = playerSide(slurpuff, List.of(gardevoir));
        PassiveContext ctx = PassiveContext.builder()
                .attackerSide(ownerSide)
                .build();

        boolean blocked = REGISTRY.blocksConditionOn(ctx, ownerSide, gardevoir,
                StatusCondition.PARALIZADO);

        assertThat(blocked).isTrue();
    }

    // ── helpers ───────────────────────────────────────────────────────────────

    private static CardInPlay pokemon(String name, String abilityName) {
        List<Ability> abilities = abilityName != null
                ? List.of(Ability.builder().name(abilityName).text("").abilityType(AbilityType.PASSIVE).build())
                : List.of();
        Card card = Card.builder()
                .id("test-" + name.toLowerCase())
                .name(name)
                .type(CardType.POKEMON_BASICO)
                .abilities(abilities)
                .build();
        return CardInPlay.builder().card(card).build();
    }

    private static CardInPlay pokemonWithFairy(String name) {
        CardInPlay card = pokemon(name, null);
        card.getAttachedEnergies().add(
                Card.builder()
                        .id("fairy-energy")
                        .name("Fairy Energy")
                        .type(CardType.ENERGIA_BASICA)
                        .elementType(ElementType.FAIRY)
                        .build());
        return card;
    }

    private static PlayerState playerSide(CardInPlay active, List<CardInPlay> bench) {
        PlayerState ps = new PlayerState();
        ps.setActivePokemon(active);
        ps.setBench(new ArrayList<>(bench));
        return ps;
    }
}
