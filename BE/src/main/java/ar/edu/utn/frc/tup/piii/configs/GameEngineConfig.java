package ar.edu.utn.frc.tup.piii.configs;

import ar.edu.utn.frc.tup.piii.engine.DefaultGameEngine;
import ar.edu.utn.frc.tup.piii.engine.GameEngine;
import ar.edu.utn.frc.tup.piii.engine.SuddenDeathBoardResetter;
import ar.edu.utn.frc.tup.piii.engine.attack.AttackProcessor;
import ar.edu.utn.frc.tup.piii.engine.attack.DefaultAttackProcessor;
import ar.edu.utn.frc.tup.piii.engine.damage.AttackPipeline;
import ar.edu.utn.frc.tup.piii.engine.damage.DamageCalculator;
import ar.edu.utn.frc.tup.piii.engine.damage.AttackHandler;
import ar.edu.utn.frc.tup.piii.engine.damage.DefaultAttackPipeline;
import ar.edu.utn.frc.tup.piii.engine.damage.DefaultDamageCalculator;
import ar.edu.utn.frc.tup.piii.engine.damage.handler.AttackPrerequisitesHandler;
import ar.edu.utn.frc.tup.piii.engine.damage.handler.AttackerSelectionsHandler;
import ar.edu.utn.frc.tup.piii.engine.damage.handler.CalculateDamageHandler;
import ar.edu.utn.frc.tup.piii.engine.damage.handler.CancelModifiersHandler;
import ar.edu.utn.frc.tup.piii.engine.damage.handler.ConfusionCheckHandler;
import ar.edu.utn.frc.tup.piii.engine.damage.handler.DamageModifiersHandler;
import ar.edu.utn.frc.tup.piii.engine.damage.handler.PostDamageEffectsHandler;
import ar.edu.utn.frc.tup.piii.engine.damage.handler.ValidateEnergyHandler;
import ar.edu.utn.frc.tup.piii.engine.effect.AbilityEffectRegistry;
import ar.edu.utn.frc.tup.piii.engine.effect.AbilityEffectStrategy;
import ar.edu.utn.frc.tup.piii.engine.effect.ApplyConditionEffect;
import ar.edu.utn.frc.tup.piii.engine.effect.AttachDestination;
import ar.edu.utn.frc.tup.piii.engine.effect.AttachEnergyEffect;
import ar.edu.utn.frc.tup.piii.engine.effect.AttackEffectRegistry;
import ar.edu.utn.frc.tup.piii.engine.effect.AttackEffectStrategy;
import ar.edu.utn.frc.tup.piii.engine.effect.CancelDefenderModifiersEffect;
import ar.edu.utn.frc.tup.piii.engine.effect.CompositeEffect;
import ar.edu.utn.frc.tup.piii.engine.effect.BenchTargetDamageEffect;
import ar.edu.utn.frc.tup.piii.engine.effect.DamageCounterMoveEffect;
import ar.edu.utn.frc.tup.piii.engine.effect.DamagePerEnergyEffect;
import ar.edu.utn.frc.tup.piii.engine.effect.DamageCondition;
import ar.edu.utn.frc.tup.piii.engine.effect.DamageCondition.Always;
import ar.edu.utn.frc.tup.piii.engine.effect.DamageCondition.IfBenchHas;
import ar.edu.utn.frc.tup.piii.engine.effect.DamageCondition.IfDefenderHasAnyDamageCounter;
import ar.edu.utn.frc.tup.piii.engine.effect.DamageCondition.IfDefenderHasType;
import ar.edu.utn.frc.tup.piii.engine.effect.DamageCondition.IfDefenderIsEX;
import ar.edu.utn.frc.tup.piii.engine.effect.DamageCondition.IfHasAnyEnergyType;
import ar.edu.utn.frc.tup.piii.engine.effect.DamageCondition.PerDamageCounter;
import ar.edu.utn.frc.tup.piii.engine.effect.DamageCondition.PerBenchedPokemon;
import ar.edu.utn.frc.tup.piii.engine.effect.DamageCondition.PerDistinctBasicEnergyType;
import ar.edu.utn.frc.tup.piii.engine.effect.DamageCondition.PerEnergyAttached;
import ar.edu.utn.frc.tup.piii.engine.effect.DamageCondition.PerTotalEnergyAttached;
import ar.edu.utn.frc.tup.piii.engine.effect.DamageTimesHeadsEffect;
import ar.edu.utn.frc.tup.piii.engine.effect.FlipNPerEffectEffect;
import ar.edu.utn.frc.tup.piii.engine.effect.FlipSource;
import ar.edu.utn.frc.tup.piii.engine.effect.DealDamageEffect;
import ar.edu.utn.frc.tup.piii.engine.effect.DrawCardsEffect;
import ar.edu.utn.frc.tup.piii.engine.effect.DeckShuffler;
import ar.edu.utn.frc.tup.piii.engine.effect.DefaultTrainerEffectRegistry;
import ar.edu.utn.frc.tup.piii.engine.effect.DiscardEnergyEffect;
import ar.edu.utn.frc.tup.piii.engine.effect.DiscardMode;
import ar.edu.utn.frc.tup.piii.engine.effect.EnergySource;
import ar.edu.utn.frc.tup.piii.engine.effect.ExtraDamageIfEffect;
import ar.edu.utn.frc.tup.piii.engine.effect.HealEffect;
import ar.edu.utn.frc.tup.piii.engine.effect.IfHeadsEffect;
import ar.edu.utn.frc.tup.piii.engine.effect.IfHeadsElseTailsEffect;
import ar.edu.utn.frc.tup.piii.engine.effect.CardFilter;
import ar.edu.utn.frc.tup.piii.engine.effect.DeckSearchEffect;
import ar.edu.utn.frc.tup.piii.engine.effect.DeckSearchSpec;
import ar.edu.utn.frc.tup.piii.engine.effect.DiscardAttachedToolEffect;
import ar.edu.utn.frc.tup.piii.engine.effect.DiscardTopOfDeckEffect;
import ar.edu.utn.frc.tup.piii.engine.effect.ForcedSwitchEffect;
import ar.edu.utn.frc.tup.piii.engine.effect.MoveEnergyEffect;
import ar.edu.utn.frc.tup.piii.engine.effect.MoveOwnEnergyEffect;
import ar.edu.utn.frc.tup.piii.engine.effect.RandomHandDiscardEffect;
import ar.edu.utn.frc.tup.piii.engine.effect.SearchDestination;
import ar.edu.utn.frc.tup.piii.engine.effect.NoEffect;
import ar.edu.utn.frc.tup.piii.engine.effect.RandomDeckShuffler;
import ar.edu.utn.frc.tup.piii.engine.effect.RandomIndexPicker;
import ar.edu.utn.frc.tup.piii.engine.effect.RandomPicker;
import ar.edu.utn.frc.tup.piii.engine.effect.RemoveAllConditionsEffect;
import ar.edu.utn.frc.tup.piii.engine.effect.ShuffleHandIntoDeckAndDrawEffect;
import ar.edu.utn.frc.tup.piii.engine.effect.ShuffleRandomFromHandEffect;
import ar.edu.utn.frc.tup.piii.engine.effect.Target;
import ar.edu.utn.frc.tup.piii.engine.model.card.ElementType;
import ar.edu.utn.frc.tup.piii.engine.effect.TrainerEffectExecutor;
import ar.edu.utn.frc.tup.piii.engine.effect.TrainerEffectRegistry;
import ar.edu.utn.frc.tup.piii.engine.effect.ability.DrawUntilHandSizeEffect;
import ar.edu.utn.frc.tup.piii.engine.effect.ability.SwapActiveWithNamedCardInHandEffect;
import ar.edu.utn.frc.tup.piii.engine.effect.trainer.CassiusEffect;
import ar.edu.utn.frc.tup.piii.engine.effect.trainer.EvosodaEffect;
import ar.edu.utn.frc.tup.piii.engine.effect.trainer.FairyGardenEffect;
import ar.edu.utn.frc.tup.piii.engine.effect.trainer.GreatBallEffect;
import ar.edu.utn.frc.tup.piii.engine.effect.trainer.HardCharmEffect;
import ar.edu.utn.frc.tup.piii.engine.effect.trainer.MaxReviveEffect;
import ar.edu.utn.frc.tup.piii.engine.effect.trainer.MuscleBandEffect;
import ar.edu.utn.frc.tup.piii.engine.effect.trainer.ProfessorSycamoreEffect;
import ar.edu.utn.frc.tup.piii.engine.effect.trainer.ProfessorsLetterEffect;
import ar.edu.utn.frc.tup.piii.engine.effect.trainer.RedCardEffect;
import ar.edu.utn.frc.tup.piii.engine.effect.trainer.RollerSkatesEffect;
import ar.edu.utn.frc.tup.piii.engine.effect.trainer.ShadowCircleEffect;
import ar.edu.utn.frc.tup.piii.engine.effect.trainer.ShaunaEffect;
import ar.edu.utn.frc.tup.piii.engine.effect.trainer.SuperPotionEffect;
import ar.edu.utn.frc.tup.piii.engine.effect.trainer.TeamFlareGruntEffect;
import ar.edu.utn.frc.tup.piii.engine.effect.ability.passive.DestinyBurstHook;
import ar.edu.utn.frc.tup.piii.engine.effect.ability.passive.ForestsCurseHook;
import ar.edu.utn.frc.tup.piii.engine.effect.ability.AnyTargetDamageCounterEffect;
import ar.edu.utn.frc.tup.piii.engine.effect.ability.UpsideDownEvolutionEffect;
import ar.edu.utn.frc.tup.piii.engine.effect.ability.WaterShurikenEffect;
import ar.edu.utn.frc.tup.piii.engine.effect.ability.passive.FurCoatHook;
import ar.edu.utn.frc.tup.piii.engine.effect.ability.passive.PassiveAbilityRegistry;
import ar.edu.utn.frc.tup.piii.engine.effect.ability.passive.SpikyShieldHook;
import ar.edu.utn.frc.tup.piii.engine.effect.ability.passive.SweetVeilHook;
import ar.edu.utn.frc.tup.piii.engine.event.DefaultMatchEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.event.MatchEventPublisher;
import ar.edu.utn.frc.tup.piii.engine.knockout.DefaultKnockoutResolver;
import ar.edu.utn.frc.tup.piii.engine.knockout.KnockoutResolver;
import ar.edu.utn.frc.tup.piii.engine.model.status.StatusCondition;
import ar.edu.utn.frc.tup.piii.engine.status.CoinFlipper;
import ar.edu.utn.frc.tup.piii.engine.status.DefaultStatusEffectManager;
import ar.edu.utn.frc.tup.piii.engine.status.RandomCoinFlipper;
import ar.edu.utn.frc.tup.piii.engine.status.StatusEffectManager;
import ar.edu.utn.frc.tup.piii.engine.turn.DefaultTurnManager;
import ar.edu.utn.frc.tup.piii.engine.turn.TurnManager;
import ar.edu.utn.frc.tup.piii.engine.validation.DefaultRuleValidator;
import ar.edu.utn.frc.tup.piii.engine.validation.RuleValidator;
import ar.edu.utn.frc.tup.piii.engine.victory.DefaultVictoryConditionChecker;
import ar.edu.utn.frc.tup.piii.engine.victory.VictoryConditionChecker;
import java.util.List;
import java.util.Map;
import ar.edu.utn.frc.tup.piii.engine.effect.modifier.PreventDamageEffect;
import ar.edu.utn.frc.tup.piii.engine.effect.modifier.DamageReductionEffect;
import ar.edu.utn.frc.tup.piii.engine.effect.modifier.DisableAttackEffect;
import ar.edu.utn.frc.tup.piii.engine.effect.modifier.DisableRetreatEffect;
import ar.edu.utn.frc.tup.piii.engine.effect.modifier.DisableAbilityEffect;
import ar.edu.utn.frc.tup.piii.engine.effect.modifier.ReuseLockEffect;
import ar.edu.utn.frc.tup.piii.engine.effect.modifier.ParryOnAttackEffect;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Assembles the {@link GameEngine} and its collaborator graph as Spring beans.
 *
 * <h2>Why this configuration only appears now (#216)</h2>
 *
 * <p>The whole {@code engine/..} package is intentionally Spring-free —
 * {@code EngineIsolationArchTest} enforces it. The engine has lived as a graph
 * of plain POJOs since #103, instantiated by hand in its unit tests. Several
 * Javadocs explicitly anticipated the host application would wire it up "in a
 * {@code @Configuration} bean" the day a runtime component needed it
 * (see {@code DefaultStatusEffectManager}, {@code DefaultTrainerEffectRegistry}).</p>
 *
 * <p>{@link ar.edu.utn.frc.tup.piii.controllers.MatchWebSocketController} (#216)
 * is the first caller to need a real {@code GameEngine} bean at runtime: it
 * receives a STOMP frame, builds an action, and feeds {@code engine.play(state,
 * action)}. So the wiring belongs in this PR — adding the controller without
 * the assembly would leave it un-runnable and would force a follow-up issue
 * just for plumbing. The same convention is used elsewhere in this module
 * ({@code MappersConfig}, {@code DeckValidatorConfig}, {@code WebSocketConfig}):
 * isolate the framework wiring next to other configs, keep the engine itself
 * Spring-clean.</p>
 *
 * <h2>Wiring layout (bottom-up)</h2>
 *
 * <ol>
 *   <li><b>Leaves</b>: {@code CoinFlipper}, {@code KnockoutResolver}, {@code
 *       VictoryConditionChecker}, {@code RuleValidator}, {@code
 *       MatchEventPublisher} — no upstream deps.</li>
 *   <li><b>Level 1</b>: {@code StatusEffectManager}, {@code AttackEffectRegistry},
 *       {@code TrainerEffectRegistry} — depend on leaves or on the fixed catalog
 *       of xy1 Trainer effects.</li>
 *   <li><b>Level 2</b>: the {@code AttackHandler} list (RF-01c chain of
 *       responsibility) → {@link AttackPipeline} → {@link DamageCalculator}.</li>
 *   <li><b>Level 3</b>: {@link AttackProcessor}, {@link TrainerEffectExecutor},
 *       {@link TurnManager} — the four direct collaborators of the facade.</li>
 *   <li><b>Top</b>: {@link GameEngine} = {@link DefaultGameEngine}.</li>
 * </ol>
 *
 * <p>The {@code AttackEffectRegistry} wires the 21 xy1 status-condition
 * attacks via the Composite + Decorator base introduced by #459: each entry
 * combines an {@link ApplyConditionEffect} leaf with optional
 * {@link CompositeEffect}, {@link IfHeadsEffect} and {@link IfHeadsElseTailsEffect}
 * wrappers. Attacks not in the map fall back to {@code NoEffect.INSTANCE}.
 * Children of #458 (heal, draw, discard energy, ...) plug in by adding more
 * leaf classes and more entries here.</p>
 *
 * <p>The {@code TrainerEffectRegistry} lists every xy1 Trainer effect
 * implemented today (15 of them, all in {@code engine/effect/trainer/}). Adding
 * a new Trainer means adding its instance here — equivalent to registering it
 * with Spring, since the engine cannot do it via {@code @Component}.</p>
 */
@Configuration
public class GameEngineConfig {

    // -------- Leaves -------------------------------------------------------

    @Bean
    public CoinFlipper coinFlipper() {
        return new RandomCoinFlipper();
    }

    @Bean
    public KnockoutResolver knockoutResolver() {
        return new DefaultKnockoutResolver();
    }

    @Bean
    public VictoryConditionChecker victoryConditionChecker() {
        return new DefaultVictoryConditionChecker();
    }

    @Bean
    public PassiveAbilityRegistry passiveAbilityRegistry(CoinFlipper coinFlipper) {
        return new PassiveAbilityRegistry(Map.of(
                SpikyShieldHook.ABILITY_NAME,  new SpikyShieldHook(),
                DestinyBurstHook.ABILITY_NAME, new DestinyBurstHook(),
                FurCoatHook.ABILITY_NAME,      new FurCoatHook(),
                ForestsCurseHook.ABILITY_NAME, new ForestsCurseHook(),
                SweetVeilHook.ABILITY_NAME,    new SweetVeilHook()
        ));
    }

    @Bean
    public RuleValidator ruleValidator(PassiveAbilityRegistry passiveAbilityRegistry,
                                       TrainerEffectRegistry trainerEffectRegistry) {
        return new DefaultRuleValidator(passiveAbilityRegistry, trainerEffectRegistry);
    }

    @Bean
    public MatchEventPublisher matchEventPublisher() {
        return new DefaultMatchEventPublisher();
    }

    @Bean
    public DeckShuffler deckShuffler() {
        return new RandomDeckShuffler();
    }

    @Bean
    public RandomPicker randomPicker() {
        return new RandomIndexPicker();
    }

    // -------- Level 1 ------------------------------------------------------

    @Bean
    public StatusEffectManager statusEffectManager(CoinFlipper coinFlipper) {
        return new DefaultStatusEffectManager(coinFlipper);
    }

    @Bean
    public AttackEffectRegistry attackEffectRegistry(StatusEffectManager statusEffectManager,
                                                     CoinFlipper coinFlipper,
                                                     MatchEventPublisher matchEventPublisher,
                                                     DeckShuffler deckShuffler,
                                                     RandomPicker picker,
                                                     PassiveAbilityRegistry passiveAbilityRegistry) {
        return new AttackEffectRegistry(Map.<String, AttackEffectStrategy>ofEntries(
                Map.entry(
                        "Poison Powder",
                        applyCondition(statusEffectManager, Target.DEFENDER, StatusCondition.ENVENENADO, passiveAbilityRegistry)),
                Map.entry(
                        "Crisis Vine",
                        new CompositeEffect(List.of(
                                applyCondition(statusEffectManager, Target.DEFENDER, StatusCondition.PARALIZADO, passiveAbilityRegistry),
                                applyCondition(statusEffectManager, Target.DEFENDER, StatusCondition.ENVENENADO, passiveAbilityRegistry)))),
                Map.entry(
                        "Glare",
                        onHeads(coinFlipper, matchEventPublisher,
                                applyCondition(statusEffectManager, Target.DEFENDER, StatusCondition.PARALIZADO, passiveAbilityRegistry))),
                Map.entry(
                        "Fake Out",
                        onHeads(coinFlipper, matchEventPublisher,
                                applyCondition(statusEffectManager, Target.DEFENDER, StatusCondition.PARALIZADO, passiveAbilityRegistry))),
                Map.entry(
                        "Hypno Headbutt",
                        applyCondition(statusEffectManager, Target.ATTACKER, StatusCondition.DORMIDO, passiveAbilityRegistry)),
                Map.entry(
                        "Stun Spore",
                        onHeads(coinFlipper, matchEventPublisher,
                                applyCondition(statusEffectManager, Target.DEFENDER, StatusCondition.PARALIZADO, passiveAbilityRegistry))),
                Map.entry(
                        "Yawn",
                        applyCondition(statusEffectManager, Target.DEFENDER, StatusCondition.DORMIDO, passiveAbilityRegistry)),
                Map.entry(
                        "Clamp Crush",
                        onHeads(coinFlipper, matchEventPublisher,
                                applyCondition(statusEffectManager, Target.DEFENDER, StatusCondition.PARALIZADO, passiveAbilityRegistry))),
                Map.entry(
                        "Lick",
                        onHeads(coinFlipper, matchEventPublisher,
                                applyCondition(statusEffectManager, Target.DEFENDER, StatusCondition.PARALIZADO, passiveAbilityRegistry))),
                Map.entry(
                        "Nuzzle",
                        onHeads(coinFlipper, matchEventPublisher,
                                applyCondition(statusEffectManager, Target.DEFENDER, StatusCondition.PARALIZADO, passiveAbilityRegistry))),
                Map.entry(
                        "Poison Jab",
                        applyCondition(statusEffectManager, Target.DEFENDER, StatusCondition.ENVENENADO, passiveAbilityRegistry)),
                Map.entry(
                        "Psybeam",
                        applyCondition(statusEffectManager, Target.DEFENDER, StatusCondition.CONFUNDIDO, passiveAbilityRegistry)),
                Map.entry(
                        "Poison Sting",
                        applyCondition(statusEffectManager, Target.DEFENDER, StatusCondition.ENVENENADO, passiveAbilityRegistry)),
                Map.entry(
                        "Poison Ring",
                        new CompositeEffect(List.of(
                                applyCondition(statusEffectManager, Target.DEFENDER, StatusCondition.ENVENENADO, passiveAbilityRegistry),
                                new DisableRetreatEffect(Target.DEFENDER)
                        ))),
                Map.entry(
                        "Confuse Ray",
                        applyCondition(statusEffectManager, Target.DEFENDER, StatusCondition.CONFUNDIDO, passiveAbilityRegistry)),
                Map.entry(
                        "Dynamic Punch",
                        onHeads(coinFlipper, matchEventPublisher,
                                applyCondition(statusEffectManager, Target.DEFENDER, StatusCondition.CONFUNDIDO, passiveAbilityRegistry))),
                Map.entry(
                        "Confusion Wave",
                        applyCondition(statusEffectManager, Target.BOTH_ACTIVE, StatusCondition.CONFUNDIDO, passiveAbilityRegistry)),
                Map.entry(
                        "Distortion Beam",
                        new IfHeadsElseTailsEffect(
                                coinFlipper,
                                applyCondition(statusEffectManager, Target.DEFENDER, StatusCondition.DORMIDO, passiveAbilityRegistry),
                                applyCondition(statusEffectManager, Target.DEFENDER, StatusCondition.CONFUNDIDO, passiveAbilityRegistry),
                                matchEventPublisher)),
                Map.entry(
                        "Signal Beam",
                        applyCondition(statusEffectManager, Target.DEFENDER, StatusCondition.CONFUNDIDO, passiveAbilityRegistry)),
                Map.entry(
                        "Metal Sound",
                        applyCondition(statusEffectManager, Target.DEFENDER, StatusCondition.CONFUNDIDO, passiveAbilityRegistry)),
                Map.entry(
                        "Body Slam",
                        onHeads(coinFlipper, matchEventPublisher,
                                applyCondition(statusEffectManager, Target.DEFENDER, StatusCondition.PARALIZADO, passiveAbilityRegistry))),
                // -------- Heal family (#460) ---------------------------------
                // Jungle Hammer also hits 1 opponent bench slot chosen before attacking (#464).
                Map.entry("Jungle Hammer",
                        new CompositeEffect(List.of(
                                heal(matchEventPublisher, Target.OWN_ACTIVE, 30),
                                benchTargetDamage(matchEventPublisher, 30)))),
                Map.entry("Leech Seed",    heal(matchEventPublisher, Target.OWN_ACTIVE, 10)),
                Map.entry("Touchdown",     heal(matchEventPublisher, Target.OWN_ACTIVE, 20)),
                Map.entry("Draining Kiss", heal(matchEventPublisher, Target.OWN_ACTIVE, 30)),
                Map.entry("Heal Bell",     heal(matchEventPublisher, Target.OWN_ALL,    10)),
                // -------- Direct-damage family (#463) ------------------------
                Map.entry("Reckless Charge", dealDamage(matchEventPublisher, Target.ATTACKER, 10)),
                Map.entry("Take Down",        dealDamage(matchEventPublisher, Target.ATTACKER, 10)),
                Map.entry("Wood Hammer",      dealDamage(matchEventPublisher, Target.ATTACKER, 10)),
                Map.entry("Double-Edge",      dealDamage(matchEventPublisher, Target.ATTACKER, 10)),
                Map.entry("Splash Bomb",
                        new IfHeadsElseTailsEffect(
                                coinFlipper,
                                NoEffect.INSTANCE,
                                dealDamage(matchEventPublisher, Target.ATTACKER, 30),
                                matchEventPublisher)),
                Map.entry("Earthquake", dealDamage(matchEventPublisher, Target.OWN_BENCH, 10)),
                // -------- Draw family (#461) ---------------------------------
                Map.entry("Me First",    drawCards(matchEventPublisher, 1)),   // Fletchling
                Map.entry("Double Draw", drawCards(matchEventPublisher, 2)),   // Lunatone
                Map.entry("Filch",       drawCards(matchEventPublisher, 1)),   // Sableye
                // -------- Deterministic energy-discard family (#462) ---------
                // Thunderbolt (Raichu): discard all energy from self.
                Map.entry(
                        "Thunderbolt",
                        discardEnergy(Target.ATTACKER, DiscardMode.ALL, 0, null)),
                // Flare Blitz (Talonflame): discard all Fire energy from self.
                Map.entry(
                        "Flare Blitz",
                        discardEnergy(Target.ATTACKER, DiscardMode.ALL, 0, ElementType.FIRE)),
                // Fire Tail Slap (Braixen): discard 1 Fire energy from self.
                Map.entry(
                        "Fire Tail Slap",
                        discardEnergy(Target.ATTACKER, DiscardMode.AMOUNT, 1, ElementType.FIRE)),
                // Heartfelt Song (Jigglypuff): defender discards 1 Darkness energy.
                Map.entry(
                        "Heartfelt Song",
                        discardEnergy(Target.DEFENDER, DiscardMode.AMOUNT, 1, ElementType.DARKNESS)),
                // -------- Interactive attack families (#464) -----------------
                // Re-pointed to attacks that actually exist in the XY1 set.
                //
                // Snipe — BenchTargetDamageEffect: fixed damage to 1 opponent
                // Benched Pokémon chosen before attacking (W/R never applied).
                Map.entry("Mach Punch",    benchTargetDamage(matchEventPublisher, 10)),  // Ledian (xy1-7)
                Map.entry("Wild Barking",  benchTargetDamage(matchEventPublisher, 20)),  // Stoutland (xy1-110)
                Map.entry("Break Through", benchTargetDamage(matchEventPublisher, 30)),  // Xerneas-EX (xy1-97/146)
                // Forced switch — defender swaps their Active with a Benched Pokémon.
                Map.entry("Knock Back", new ForcedSwitchEffect()),  // Krookodile (xy1-71)
                Map.entry("Whirlwind",  new ForcedSwitchEffect()),
                Map.entry("Fling Away", new ForcedSwitchEffect()),
                // Deck search → Hand/Bench.
                Map.entry("Nasty Plot",
                        new DeckSearchEffect(new DeckSearchSpec(1, CardFilter.any(),
                                SearchDestination.HAND))),           // Zorua (xy1-72)
                Map.entry("Water Duplicates",
                        new DeckSearchEffect(new DeckSearchSpec(3, CardFilter.byName("Frogadier"),
                                SearchDestination.BENCH))),
                Map.entry("Magical Ribbon",
                        new DeckSearchEffect(new DeckSearchSpec(3, CardFilter.any(),
                                SearchDestination.HAND))),
                Map.entry("Sparkling Wish",
                        new DeckSearchEffect(new DeckSearchSpec(1, CardFilter.any(),
                                SearchDestination.HAND))),
                // Cat. A interactive — per-energy damage / counter move / own-energy move.
                Map.entry("Hyper Deep Sea", new DamagePerEnergyEffect(10)),
                Map.entry("Dark Corridor",  new DamageCounterMoveEffect(matchEventPublisher, 1)),
                Map.entry("Entrainment",    new MoveOwnEnergyEffect()),
                // Cat. C random-discard.
                Map.entry("Vine Lasso", new RandomHandDiscardEffect(3, coinFlipper)),
                // -------- Conditional extra-damage family (#466) -------------
                // Per-unit ("for each ...") bonuses.
                Map.entry("Blaze Ball",
                        extraDamageIf(new PerEnergyAttached(Target.ATTACKER, ElementType.FIRE), 20)),
                Map.entry("Hydro Pump",
                        extraDamageIf(new PerEnergyAttached(Target.ATTACKER, ElementType.WATER), 20)),
                Map.entry("Rage",
                        extraDamageIf(new PerDamageCounter(Target.ATTACKER), 10)),
                Map.entry("Second Bite",
                        extraDamageIf(new PerDamageCounter(Target.DEFENDER), 10)),
                // Coin-flip flat bonuses: "Flip a coin. If heads, +X" (Always + onHeads).
                // "Pummel" is shared by Gurdurr (xy1-66) and Timburr (xy1-65), same +20.
                Map.entry("Pummel",       onHeads(coinFlipper, matchEventPublisher, extraDamageIf(new Always(), 20))),
                Map.entry("Jump On",      onHeads(coinFlipper, matchEventPublisher, extraDamageIf(new Always(), 20))),
                Map.entry("Water Splash", onHeads(coinFlipper, matchEventPublisher, extraDamageIf(new Always(), 20))),
                Map.entry("Aerial Ace",   onHeads(coinFlipper, matchEventPublisher, extraDamageIf(new Always(), 30))),
                // Game-state conditional flat bonuses.
                Map.entry("Core Splash",
                        extraDamageIf(new IfHasAnyEnergyType(Target.ATTACKER, ElementType.PSYCHIC), 30)),
                // "Tailspin Piledriver" is shared by both Skarmory-EX prints (xy1-80, xy1-145).
                Map.entry("Tailspin Piledriver",
                        extraDamageIf(new IfDefenderHasAnyDamageCounter(), 40)),
                Map.entry("Bite Off",
                        extraDamageIf(new IfDefenderIsEX(), 60)),
                Map.entry("Leaf Munch",
                        extraDamageIf(new IfDefenderHasType(ElementType.GRASS), 20)),
                Map.entry("Cosmic Spin",
                        extraDamageIf(new IfBenchHas("Lunatone"), 30)),
                Map.entry("Colorful Wind",
                        extraDamageIf(new PerDistinctBasicEnergyType(Target.ATTACKER), 30)),
                // -------- Attach-energy family (#467) ------------------------
                // Flame Charge (xy1-27): search deck for a Fire Energy -> self.
                Map.entry("Flame Charge",
                        attachFromDeck(matchEventPublisher, ElementType.FIRE, AttachDestination.SELF, deckShuffler)),
                // Gather Energy (xy1-89): search deck for any basic Energy -> chosen Pokemon.
                Map.entry("Gather Energy",
                        attachFromDeck(matchEventPublisher, null, AttachDestination.SELECTED, deckShuffler)),
                // Geomancy (xy1-96): search deck for a Fairy Energy -> each chosen Bench.
                Map.entry("Geomancy",
                        attachFromDeck(matchEventPublisher, ElementType.FAIRY, AttachDestination.SELECTED, deckShuffler)),
                // Dig Out (xy1-60): discard top; if Fighting Energy, attach to self.
                Map.entry("Dig Out",
                        attachFromDeckTop(matchEventPublisher, ElementType.FIGHTING, AttachDestination.SELF)),
                // Oblivion Wing (xy1-78): attach Darkness Energy from discard -> chosen Bench.
                Map.entry("Oblivion Wing",
                        attachFromDiscard(matchEventPublisher, ElementType.DARKNESS, AttachDestination.SELECTED)),
                // Y Cyclone (xy1-79/144): move an Energy from self -> chosen own Bench.
                Map.entry("Y Cyclone", new MoveEnergyEffect(MoveEnergyEffect.Side.OWN, matchEventPublisher)),
                // Tricky Steps (xy1-50): may move opp Active's Energy -> opp Bench.
                Map.entry("Tricky Steps", new MoveEnergyEffect(MoveEnergyEffect.Side.OPPONENT, matchEventPublisher)),
                // -------- Turn-spanning effects family (#470) ----------------
                Map.entry("Gastro Acid", new DisableAbilityEffect(Target.DEFENDER)),
                Map.entry("Corner", new DisableRetreatEffect(Target.DEFENDER)),
                Map.entry("Harden", new PreventDamageEffect(Target.ATTACKER)),
                Map.entry("Mental Panic", new ParryOnAttackEffect(coinFlipper)),
                Map.entry("King's Shield", new CompositeEffect(List.of(
                        new PreventDamageEffect(Target.ATTACKER),
                        new ReuseLockEffect()
                ))),
                Map.entry("X Blast", new ReuseLockEffect()),
                Map.entry("Rock Wrecker", new DisableAttackEffect(Target.ATTACKER)),
                Map.entry("Darkness Blade", new IfHeadsElseTailsEffect(
                        coinFlipper,
                        NoEffect.INSTANCE,
                        new DisableAttackEffect(Target.ATTACKER),
                        matchEventPublisher
                )),
                Map.entry("Scrunch", new IfHeadsEffect(coinFlipper, new PreventDamageEffect(Target.ATTACKER), matchEventPublisher)),
                Map.entry("Dig", new IfHeadsEffect(coinFlipper, new PreventDamageEffect(Target.ATTACKER), matchEventPublisher)),
                Map.entry("Leaf Guard", new DamageReductionEffect(Target.ATTACKER, 20)),
                // Flash Needle (Beedrill xy1-5) — DMG_TIMES_X (40× heads, flip 3) composed with
                // the "if all 3 heads, prevent next-turn attacks" tertiary from #470. Note: the
                // damage hook and the prevent chain flip the coin independently for now; a
                // shared 3-flip sample requires a dedicated leaf (follow-up).
                Map.entry("Flash Needle", new CompositeEffect(List.of(
                        damageTimesHeads(coinFlipper, new FlipSource.FixedFlips(3), 40),
                        new IfHeadsEffect(coinFlipper, new IfHeadsEffect(coinFlipper, new IfHeadsEffect(coinFlipper, new PreventDamageEffect(Target.ATTACKER), matchEventPublisher), matchEventPublisher), matchEventPublisher)))),
                // NOTE (#467): one XY1 attach attack still waits on a combo family:
                //   - "Energy Glide" (xy1-46/143) attaches Lightning from deck to self and then
                //     switches the active — the switch effect family is not implemented yet.
                // NOTE: "Flamethrower" is intentionally omitted from this registry.
                // Both Simisear (discard 1 Fire) and Slugma (discard any 1, interactive #464)
                // share the same attack name, which is a known registry limitation.
                // The ambiguity must be resolved by keying on card-id + attack-name before
                // either entry can be registered. Tracked in #464.
                // -------- Misc effect families (#471) ------------------------
                // Corsola "Refresh" (xy1-36): heal 30 on self + remove all conditions from self.
                Map.entry("Refresh",
                        new CompositeEffect(List.of(
                                heal(matchEventPublisher, Target.OWN_ACTIVE, 30),
                                removeConditions(matchEventPublisher, statusEffectManager, Target.ATTACKER)))),
                // Gurdurr "Hammer Arm" (xy1-66): discard top-1 card of opponent's deck.
                Map.entry("Hammer Arm", discardTopOfDeck(matchEventPublisher, Target.DEFENDER, 1)),
                // Skarmory-EX "Joust" (xy1-80): discard Tool attached to opponent's Active.
                Map.entry("Joust", discardTool(matchEventPublisher, Target.DEFENDER)),
                // Phantump "Astonish" (xy1-54): shuffle 1 random card from opponent's hand into deck.
                Map.entry("Astonish", shuffleRandomFromHand(matchEventPublisher, Target.DEFENDER, deckShuffler, picker)),
                // Talonflame "Devastating Wind" (xy1-28): opponent shuffles hand -> deck, draws 4.
                Map.entry("Devastating Wind", shuffleHandIntoDeckAndDraw(matchEventPublisher, Target.DEFENDER, 4, deckShuffler)),
                // -------- Cancel weakness/resistance family (#469) -----------
                // Mist Slash (Greninja xy1-41): damage ignores Weakness, Resistance and any defender effect.
                Map.entry("Mist Slash",   cancelModifiers(false, false, true, matchEventPublisher)),
                // Rock Tumble (Dugtrio xy1-59) / Puncture (Inkay/Malamar) / Buster Swing (Aegislash xy1-85):
                // damage ignores Resistance. NOTE: Rhyperior "Rock Wrecker" (W+R) is deferred to #470 — it
                // also forbids attacking next turn (turn-spanning), so it lands there as a composite.
                Map.entry("Rock Tumble",  cancelModifiers(false, true, false, matchEventPublisher)),
                Map.entry("Puncture",     cancelModifiers(false, true, false, matchEventPublisher)),
                Map.entry("Buster Swing", cancelModifiers(false, true, false, matchEventPublisher)),
                // -------- DMG_TIMES_X family (#468), flip-based -----------
                // Catalog base for these attacks is empty ("X×" suffix); the multiplied total
                // arrives via extraBaseDamage and CalculateDamageHandler folds it into the base
                // before x2 Weakness.
                // Chespin "Pin Missile" (xy1-12): flip 4 → 10× heads.
                Map.entry("Pin Missile",        damageTimesHeads(coinFlipper, new FlipSource.FixedFlips(4), 10)),
                // Cloyster "Spike Cannon" (xy1-32): flip 5 → 30× heads.
                Map.entry("Spike Cannon",       damageTimesHeads(coinFlipper, new FlipSource.FixedFlips(5), 30)),
                // Doublade "Dual Blades" (xy1-84): flip 2 → 30× heads.
                Map.entry("Dual Blades",        damageTimesHeads(coinFlipper, new FlipSource.FixedFlips(2), 30)),
                // Doduo "Double Hit" (xy1-98): flip 2 → 30× heads.
                Map.entry("Double Hit",         damageTimesHeads(coinFlipper, new FlipSource.FixedFlips(2), 30)),
                // Bibarel "Double Headbutt" (xy1-107): flip 2 → 30× heads (variant wording).
                Map.entry("Double Headbutt",    damageTimesHeads(coinFlipper, new FlipSource.FixedFlips(2), 30)),
                // Whirlipede "Continuous Tumble" (xy1-52): flip-until-tails → 30× heads.
                Map.entry("Continuous Tumble",  damageTimesHeads(coinFlipper, new FlipSource.FlipUntilTails(), 30)),
                // Rhyperior "Rock Black" (xy1-62): flip 1 per Fighting Energy attached → 50× heads.
                Map.entry("Rock Black",         damageTimesHeads(coinFlipper,
                        new FlipSource.FlipPerCondition(new PerEnergyAttached(Target.ATTACKER, ElementType.FIGHTING)), 50)),
                // Tauros "Seething Anger" (xy1-100): flip 1 per damage counter on self → 30× heads.
                Map.entry("Seething Anger",     damageTimesHeads(coinFlipper,
                        new FlipSource.FlipPerCondition(new PerDamageCounter(Target.ATTACKER)), 30)),
                // -------- DMG_TIMES_X family (#468), state-only ----------
                // Modeled by reusing #466's ExtraDamageIfEffect: catalog base = 0, extraBaseDamage
                // = damagePerUnit × count(state). Same hook, same wiring as the +X conditional bonus.
                // Raichu "Circle Circuit" (xy1-43): 20× number of own Benched Pokémon.
                Map.entry("Circle Circuit",     extraDamageIf(new PerBenchedPokemon(), 20)),
                // Wigglytuff "Balloon Barrage" (xy1-90): 20× total Energy attached to self.
                Map.entry("Balloon Barrage",    extraDamageIf(new PerTotalEnergyAttached(Target.ATTACKER), 20)),
                // -------- FLIP_PER_X family (#468) -----------------------
                // Lapras "Seafaring" (xy1-35): flip 3 coins; for each heads, attach 1 Water Energy
                // from discard to a Benched Pokémon the player picks. The inner attach reads
                // selectedTargets (#464 picker), so the "in any way you like" choice happens once
                // and every heads attaches to that same set; full per-heads independent picking is
                // a follow-up gated by #464's bench picker integration.
                Map.entry("Seafaring",          new FlipNPerEffectEffect(coinFlipper, 3,
                        attachFromDiscard(ElementType.WATER, AttachDestination.SELECTED),
                        FlipNPerEffectEffect.Side.HEADS))
                // NOTE: Malamar "Mental Trash" (xy1-76) — "Opponent flips 4 coins; for each tails,
                // opponent discards a random card from their hand" — needs a RandomHandDiscardEffect
                // targeting the opponent and TAILS side. The leaf class lives in #464 (Juan's WIP);
                // register once #464 merges.
        ));
    }

    @Bean
    public AbilityEffectRegistry abilityEffectRegistry() {
        return new AbilityEffectRegistry(Map.of(
                // Greninja (xy1-41) — Water Shuriken: discard a Water Energy from hand,
                // place 3 damage counters on any opponent Pokémon (#505).
                "Water Shuriken", new WaterShurikenEffect(new AnyTargetDamageCounterEffect(3)),
                // Inkay (xy1-52) — Upside-Down Evolution: evolve Inkay → Malamar from deck
                // while CONFUSED (#505).
                "Upside-Down Evolution", new UpsideDownEvolutionEffect("Malamar")
        ));
    }

    private static ApplyConditionEffect applyCondition(
            StatusEffectManager statusEffects, Target target, StatusCondition condition,
            PassiveAbilityRegistry passive) {
        return new ApplyConditionEffect(statusEffects, target, condition, passive);
    }

    private static IfHeadsEffect onHeads(CoinFlipper coin, MatchEventPublisher events, AttackEffectStrategy inner) {
        return new IfHeadsEffect(coin, inner, events);
    }

    private static HealEffect heal(MatchEventPublisher events, Target target, int amount) {
        return new HealEffect(events, target, amount);
    }

    private static DealDamageEffect dealDamage(MatchEventPublisher events, Target target, int amount) {
        return new DealDamageEffect(events, target, amount);
    }

    private static CancelDefenderModifiersEffect cancelModifiers(
            boolean cancelWeakness, boolean cancelResistance, boolean cancelAll, MatchEventPublisher events) {
        return new CancelDefenderModifiersEffect(cancelWeakness, cancelResistance, cancelAll, events);
    }

    private static DrawCardsEffect drawCards(MatchEventPublisher events, int amount) {
        return new DrawCardsEffect(events, amount);
    }

    private static DiscardEnergyEffect discardEnergy(
            Target target, DiscardMode mode, int amount, ElementType energyType) {
        return new DiscardEnergyEffect(target, mode, amount, energyType);
    }

    private static BenchTargetDamageEffect benchTargetDamage(MatchEventPublisher events, int amount) {
        return new BenchTargetDamageEffect(events, amount);
    }

    private static ExtraDamageIfEffect extraDamageIf(DamageCondition condition, int extraPerUnit) {
        return new ExtraDamageIfEffect(condition, extraPerUnit);
    }

    private static DamageTimesHeadsEffect damageTimesHeads(
            CoinFlipper coin, FlipSource source, int damagePerHead) {
        return new DamageTimesHeadsEffect(coin, source, damagePerHead);
    }

    private static AttachEnergyEffect attachFromDeck(
            MatchEventPublisher events, ElementType energyType, AttachDestination destination, DeckShuffler shuffler) {
        return new AttachEnergyEffect(events, EnergySource.DECK_SEARCH, energyType, destination, shuffler);
    }

    private static AttachEnergyEffect attachFromDeckTop(
            MatchEventPublisher events, ElementType energyType, AttachDestination destination) {
        return new AttachEnergyEffect(events, EnergySource.DECK_TOP, energyType, destination, null);
    }

    private static AttachEnergyEffect attachFromDiscard(
            MatchEventPublisher events, ElementType energyType, AttachDestination destination) {
        return new AttachEnergyEffect(events, EnergySource.DISCARD, energyType, destination, null);
    }

    private static AttachEnergyEffect attachFromDiscard(
            ElementType energyType, AttachDestination destination) {
        return new AttachEnergyEffect(null, EnergySource.DISCARD, energyType, destination, null);
    }

    private static RemoveAllConditionsEffect removeConditions(
            MatchEventPublisher events, StatusEffectManager statusEffects, Target target) {
        return new RemoveAllConditionsEffect(statusEffects, events, target);
    }

    private static DiscardTopOfDeckEffect discardTopOfDeck(MatchEventPublisher events, Target side, int amount) {
        return new DiscardTopOfDeckEffect(events, side, amount);
    }

    private static DiscardAttachedToolEffect discardTool(MatchEventPublisher events, Target target) {
        return new DiscardAttachedToolEffect(events, target);
    }

    private static ShuffleRandomFromHandEffect shuffleRandomFromHand(
            MatchEventPublisher events, Target target, DeckShuffler shuffler, RandomPicker picker) {
        return new ShuffleRandomFromHandEffect(events, target, shuffler, picker);
    }

    private static ShuffleHandIntoDeckAndDrawEffect shuffleHandIntoDeckAndDraw(
            MatchEventPublisher events, Target target, int drawCount, DeckShuffler shuffler) {
        return new ShuffleHandIntoDeckAndDrawEffect(events, target, drawCount, shuffler);
    }

    @Bean
    public TrainerEffectRegistry trainerEffectRegistry(CoinFlipper coinFlipper,
                                                       DeckShuffler deckShuffler) {
        return new DefaultTrainerEffectRegistry(List.of(
                new RollerSkatesEffect(coinFlipper),
                new FairyGardenEffect(),
                new ProfessorSycamoreEffect(),
                new EvosodaEffect(deckShuffler),
                new HardCharmEffect(),
                new SuperPotionEffect(),
                new ProfessorsLetterEffect(deckShuffler),
                new ShaunaEffect(deckShuffler),
                new TeamFlareGruntEffect(),
                new MaxReviveEffect(),
                new MuscleBandEffect(),
                new RedCardEffect(deckShuffler),
                new ShadowCircleEffect(),
                new GreatBallEffect(deckShuffler),
                new CassiusEffect(deckShuffler)
        ));
    }

    // -------- Level 2 — RF-01c chain --------------------------------------

    @Bean
    public List<AttackHandler> attackHandlers(CoinFlipper coinFlipper,
                                              StatusEffectManager statusEffectManager,
                                              AttackEffectRegistry attackEffectRegistry,
                                              PassiveAbilityRegistry passiveAbilityRegistry) {
        // Order matters: it is the 7 steps of RF-01c. Each handler short-circuits
        // the pipeline when it rejects.
        return List.of(
                new ValidateEnergyHandler(),
                new ConfusionCheckHandler(coinFlipper),
                new AttackerSelectionsHandler(attackEffectRegistry),
                new AttackPrerequisitesHandler(statusEffectManager),
                new CancelModifiersHandler(attackEffectRegistry),
                new DamageModifiersHandler(attackEffectRegistry),
                new CalculateDamageHandler(passiveAbilityRegistry),
                new PostDamageEffectsHandler(attackEffectRegistry)
        );
    }

    @Bean
    public AttackPipeline attackPipeline(List<AttackHandler> attackHandlers) {
        return new DefaultAttackPipeline(attackHandlers);
    }

    @Bean
    public DamageCalculator damageCalculator(AttackPipeline attackPipeline) {
        return new DefaultDamageCalculator(attackPipeline);
    }

    // -------- Level 3 — facade collaborators ------------------------------

    @Bean
    public AttackProcessor attackProcessor(DamageCalculator damageCalculator,
                                           KnockoutResolver knockoutResolver,
                                           VictoryConditionChecker victoryConditionChecker,
                                           MatchEventPublisher matchEventPublisher,
                                           PassiveAbilityRegistry passiveAbilityRegistry,
                                           CoinFlipper coinFlipper) {
        return new DefaultAttackProcessor(
                damageCalculator, knockoutResolver, victoryConditionChecker, matchEventPublisher,
                passiveAbilityRegistry, coinFlipper);
    }

    @Bean
    public TrainerEffectExecutor trainerEffectExecutor(TrainerEffectRegistry trainerEffectRegistry,
                                                       MatchEventPublisher matchEventPublisher) {
        return new TrainerEffectExecutor(trainerEffectRegistry, matchEventPublisher);
    }

    @Bean
    public TurnManager turnManager(StatusEffectManager statusEffectManager,
                                   KnockoutResolver knockoutResolver,
                                   VictoryConditionChecker victoryConditionChecker,
                                   MatchEventPublisher matchEventPublisher) {
        return new DefaultTurnManager(statusEffectManager, knockoutResolver, victoryConditionChecker, matchEventPublisher);
    }

    // -------- Top — the facade --------------------------------------------

    @Bean
    public SuddenDeathBoardResetter suddenDeathBoardResetter(DeckShuffler deckShuffler) {
        return new SuddenDeathBoardResetter(deckShuffler);
    }

    @Bean
    public GameEngine gameEngine(RuleValidator ruleValidator,
                                 AttackProcessor attackProcessor,
                                 TrainerEffectExecutor trainerEffectExecutor,
                                 AbilityEffectRegistry abilityEffectRegistry,
                                 TurnManager turnManager,
                                 VictoryConditionChecker victoryConditionChecker,
                                 MatchEventPublisher matchEventPublisher,
                                 KnockoutResolver knockoutResolver,
                                 SuddenDeathBoardResetter suddenDeathBoardResetter,
                                 DeckShuffler deckShuffler,
                                 PassiveAbilityRegistry passiveAbilityRegistry) {
        return new DefaultGameEngine(
                ruleValidator,
                attackProcessor,
                trainerEffectExecutor,
                abilityEffectRegistry,
                turnManager,
                victoryConditionChecker,
                matchEventPublisher,
                knockoutResolver,
                suddenDeathBoardResetter,
                deckShuffler,
                passiveAbilityRegistry);
    }
}
