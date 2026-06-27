package ar.edu.utn.frc.tup.piii.engine.effect;

import static org.assertj.core.api.Assertions.assertThat;

import ar.edu.utn.frc.tup.piii.configs.GameEngineConfig;
import ar.edu.utn.frc.tup.piii.engine.action.TargetRef;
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
import ar.edu.utn.frc.tup.piii.engine.event.DefaultMatchEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Attack;
import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import ar.edu.utn.frc.tup.piii.engine.model.card.CardType;
import ar.edu.utn.frc.tup.piii.engine.model.card.ElementType;
import ar.edu.utn.frc.tup.piii.engine.model.state.GameState;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import ar.edu.utn.frc.tup.piii.engine.effect.ability.passive.PassiveAbilityRegistry;
import ar.edu.utn.frc.tup.piii.engine.status.CoinFlipper;
import ar.edu.utn.frc.tup.piii.engine.status.DefaultStatusEffectManager;
import ar.edu.utn.frc.tup.piii.engine.status.StatusEffectManager;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * End-to-end RF-01c walkthrough for the ATTACH_ENERGY family (#467), wired
 * through the <em>real</em> {@link GameEngineConfig#attackEffectRegistry} so the
 * test doubles as a registration check: each attack name resolves to the right
 * strategy and, run through the full handler chain, attaches the right Energy.
 */
class AttachEnergyEffectIntegrationTest {

    private static final CoinFlipper ALWAYS_HEADS = () -> true;
    private static final StatusEffectManager STATUS_EFFECTS =
            new DefaultStatusEffectManager(ALWAYS_HEADS);
    private static final DeckShuffler NOOP_SHUFFLER = deck -> { };
    private static final RandomPicker FIRST_PICKER = bound -> 0;
    private static final PassiveAbilityRegistry NO_PASSIVES = new PassiveAbilityRegistry(Map.of());

    private final MatchEventPublisher events = new DefaultMatchEventPublisher();
    private final AttackEffectRegistry registry = new GameEngineConfig()
            .attackEffectRegistry(STATUS_EFFECTS, ALWAYS_HEADS, events, NOOP_SHUFFLER, FIRST_PICKER, NO_PASSIVES);

    private final DamageCalculator calculator = new DefaultDamageCalculator(
            new DefaultAttackPipeline(List.of(
                    new ValidateEnergyHandler(),
                    new ConfusionCheckHandler(ALWAYS_HEADS),
                    new AttackerSelectionsHandler(registry),
                    new AttackPrerequisitesHandler(STATUS_EFFECTS),
                    new CancelModifiersHandler(registry),
                    new CalculateDamageHandler(NO_PASSIVES),
                    new PostDamageEffectsHandler(registry))));

    @Nested
    @DisplayName("Registración en GameEngineConfig")
    class Registration {

        @Test
        @DisplayName("los 5 attach resuelven a AttachEnergyEffect")
        void attachAttacksResolveToAttachEffect() {
            assertThat(registry.find("Flame Charge")).isInstanceOf(AttachEnergyEffect.class);
            assertThat(registry.find("Gather Energy")).isInstanceOf(AttachEnergyEffect.class);
            assertThat(registry.find("Geomancy")).isInstanceOf(AttachEnergyEffect.class);
            assertThat(registry.find("Dig Out")).isInstanceOf(AttachEnergyEffect.class);
            assertThat(registry.find("Oblivion Wing")).isInstanceOf(AttachEnergyEffect.class);
        }

        @Test
        @DisplayName("los 2 move resuelven a MoveEnergyEffect")
        void moveAttacksResolveToMoveEffect() {
            assertThat(registry.find("Y Cyclone")).isInstanceOf(MoveEnergyEffect.class);
            assertThat(registry.find("Tricky Steps")).isInstanceOf(MoveEnergyEffect.class);
        }
    }

    @Test
    @DisplayName("Flame Charge — busca Fire en el mazo y la adjunta al activo")
    void flameCharge_attachesFireFromDeckToSelf() {
        CardInPlay attacker = pokemonWith(ElementType.COLORLESS);
        PlayerState side = sideOf(attacker,
                deck(pokemonCard("p"), basicEnergy("fire", ElementType.FIRE)),
                discard());
        GameState state = duel(side);

        calculator.compute(state, attack("Flame Charge"), List.of());

        assertThat(attacker.getAttachedEnergies()).extracting(Card::getId).contains("fire");
        assertThat(side.getDeckPile()).extracting(Card::getId).containsExactly("p");
    }

    @Test
    @DisplayName("Oblivion Wing — adjunta Darkness del descarte al benchado elegido")
    void oblivionWing_attachesDarknessFromDiscardToChosenBench() {
        CardInPlay attacker = pokemonWith(ElementType.COLORLESS);
        CardInPlay bench0 = pokemonWith();
        PlayerState side = sideOf(attacker, deck(), discard(basicEnergy("dark", ElementType.DARKNESS)));
        side.getBench().add(bench0);
        GameState state = duel(side);

        calculator.compute(state, attack("Oblivion Wing"), List.of(TargetRef.bench(Player.ONE, 0)));

        assertThat(bench0.getAttachedEnergies()).extracting(Card::getId).containsExactly("dark");
        assertThat(side.getDiscardPile()).isEmpty();
    }

    @Test
    @DisplayName("Dig Out — tope Fighting: lo adjunta al activo")
    void digOut_topIsFighting_attaches() {
        CardInPlay attacker = pokemonWith(ElementType.COLORLESS);
        PlayerState side = sideOf(attacker,
                deck(basicEnergy("ft", ElementType.FIGHTING), pokemonCard("p")), discard());
        GameState state = duel(side);

        calculator.compute(state, attack("Dig Out"), List.of());

        assertThat(attacker.getAttachedEnergies()).extracting(Card::getId).contains("ft");
        assertThat(side.getDiscardPile()).isEmpty();
    }

    @Test
    @DisplayName("Dig Out — tope no-Fighting: va al descarte, no adjunta")
    void digOut_topNotFighting_discards() {
        CardInPlay attacker = pokemonWith(ElementType.COLORLESS);
        PlayerState side = sideOf(attacker,
                deck(basicEnergy("water", ElementType.WATER), pokemonCard("p")), discard());
        GameState state = duel(side);

        calculator.compute(state, attack("Dig Out"), List.of());

        assertThat(attacker.getAttachedEnergies()).extracting(Card::getId).doesNotContain("water");
        assertThat(side.getDiscardPile()).extracting(Card::getId).containsExactly("water");
    }

    @Test
    @DisplayName("Y Cyclone — mueve una energía del activo propio al benchado elegido")
    void yCyclone_movesEnergyToOwnBench() {
        CardInPlay attacker = pokemonWith(ElementType.WATER);
        CardInPlay bench0 = pokemonWith();
        PlayerState side = sideOf(attacker, deck(), discard());
        side.getBench().add(bench0);
        GameState state = duel(side);

        calculator.compute(state, attack("Y Cyclone"), List.of(TargetRef.bench(Player.ONE, 0)));

        assertThat(attacker.getAttachedEnergies()).isEmpty();
        assertThat(bench0.getAttachedEnergies()).hasSize(1);
    }

    // --- helpers ------------------------------------------------------------

    private static Card pokemonCard(String id) {
        return Card.builder().id(id).type(CardType.POKEMON_BASICO).hp(100).build();
    }

    private static Card basicEnergy(String id, ElementType element) {
        return Card.builder().id(id).type(CardType.ENERGIA_BASICA).elementType(element).build();
    }

    private static CardInPlay pokemonWith(ElementType... attachedElements) {
        List<Card> attached = new ArrayList<>();
        int i = 0;
        for (ElementType e : attachedElements) {
            attached.add(basicEnergy("cost-" + (i++), e));
        }
        return CardInPlay.builder()
                .card(Card.builder().id("xy1-1").type(CardType.POKEMON_BASICO).hp(100)
                        .elementType(ElementType.COLORLESS).build())
                .attachedEnergies(attached)
                .build();
    }

    private static Deque<Card> deck(Card... cards) {
        return new ArrayDeque<>(List.of(cards));
    }

    private static List<Card> discard(Card... cards) {
        return new ArrayList<>(List.of(cards));
    }

    private static PlayerState sideOf(CardInPlay active, Deque<Card> deck, List<Card> discard) {
        return PlayerState.builder()
                .activePokemon(active)
                .bench(new ArrayList<>())
                .deckPile(deck)
                .discardPile(discard)
                .hand(new ArrayList<>())
                .build();
    }

    private static GameState duel(PlayerState attackerSide) {
        Map<Player, PlayerState> players = new EnumMap<>(Player.class);
        players.put(Player.ONE, attackerSide);
        players.put(Player.TWO, PlayerState.builder()
                .activePokemon(pokemonWith())
                .bench(new ArrayList<>())
                .deckPile(deck())
                .discardPile(discard())
                .hand(new ArrayList<>())
                .build());
        return GameState.builder().currentPlayer(Player.ONE).players(players).build();
    }

    private static Attack attack(String name) {
        return Attack.builder()
                .name(name)
                .baseDamage(0)
                .energyCost(List.of(ElementType.COLORLESS))
                .build();
    }
}
