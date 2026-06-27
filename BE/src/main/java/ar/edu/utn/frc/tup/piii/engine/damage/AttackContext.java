package ar.edu.utn.frc.tup.piii.engine.damage;

import ar.edu.utn.frc.tup.piii.engine.action.TargetRef;
import ar.edu.utn.frc.tup.piii.engine.effect.DeckSearchSpec;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Attack;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import ar.edu.utn.frc.tup.piii.engine.model.state.StadiumInPlay;
import java.util.ArrayList;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Mutable state that travels through the {@link AttackPipeline} (RF-01c).
 * Each {@link AttackHandler} reads from and writes to this object as the
 * attack flows through the seven steps.
 *
 * <p>Inputs ({@code attacker}, {@code defender}, {@code attack}) are set by
 * the {@code DamageCalculator} when building the context and stay constant
 * during the chain. {@code damage} starts at the attack's base damage in step
 * 6 and is then transformed by the same step's sub-sequence. {@code aborted}
 * lets any handler short-circuit the chain (e.g. step 1 when energy is
 * insufficient).</p>
 *
 * <p>This is a plain data carrier — it holds no rule logic. The rules live in
 * the handlers.</p>
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AttackContext {

    /** Active Pokémon performing the attack (RF-01c step 6). */
    private CardInPlay attacker;

    /** Opposing active Pokémon receiving the attack (RF-01c step 6). */
    private CardInPlay defender;

    /** Attack definition being resolved through the chain. */
    private Attack attack;

    /** Running damage in HP (multiple of 10 once step 6 finishes). */
    @Builder.Default
    private int damage = 0;

    /**
     * Self-damage dealt to the attacker outside of the defender-targeted
     * damage flow. Used by the Confused self-hit (RF-01c step 2: tails on the
     * confusion flip puts 30 HP on the attacker). The field is wired now so the
     * pipeline contract is stable; it stays {@code 0} until #91 fleshes out
     * {@code ConfusionCheckHandler}.
     */
    @Builder.Default
    private int additionalAttackerDamage = 0;

    /**
     * Conditional bonus to the attack's own damage coming from its effect text
     * (RF-01c step 5.5, #466): the EXTRA_DAMAGE_IF family ("does 30 more damage
     * if the Defending Pokémon is Asleep", "+20 for each Fire Energy attached",
     * ...). Accumulated by {@code ExtraDamageIfEffect.applyDamageModifier} and
     * folded into the base by {@code CalculateDamageHandler} <em>before</em> the
     * x2 Weakness multiply, matching the TCG ordering where "does more damage"
     * effects feed the number that Weakness then doubles. Stays {@code 0} for
     * attacks whose damage is purely the printed value.
     */
    @Builder.Default
    private int extraBaseDamage = 0;

    /** When true, the {@link AttackPipeline} stops iterating handlers. */
    @Builder.Default
    private boolean aborted = false;

    /**
     * Set by a step-5 {@code applyCancelModifiers} effect to nullify the
     * defender's Weakness for this attack only (RF-01c, #469). Read by
     * {@code CalculateDamageHandler} to skip the ×2 Weakness multiplier.
     */
    @Builder.Default
    private boolean weaknessCancelled = false;

    /**
     * Set by a step-5 effect to nullify the defender's Resistance for this
     * attack only (RF-01c, #469). Read by {@code CalculateDamageHandler} to skip
     * the −20 Resistance reduction.
     */
    @Builder.Default
    private boolean resistanceCancelled = false;

    /**
     * Set by a step-5 effect whose text reads "isn't affected by any effects on
     * your opponent's Active Pokémon" (e.g. Greninja "Mist Slash", #469). Implies
     * both Weakness and Resistance are cancelled and also suppresses the
     * defender's Tool reduction (Hard Charm) in {@code CalculateDamageHandler}.
     */
    @Builder.Default
    private boolean allDefenderEffectsCancelled = false;

    /**
     * Targets the attacker declared for the attack's effect text (#101, RF-01c
     * step 3), copied from {@code AttackAction.selectedTargets} by the caller
     * that builds this context. Read by the attack's
     * {@code AttackEffectStrategy.applySelections}; empty when the attack asks
     * for no choice.
     */
    @Builder.Default
    private List<TargetRef> selectedTargets = List.of();

    /**
     * Stadium currently on the shared field (RF-02), or {@code null} when none
     * is in play. Copied from {@code GameState.sharedField} by the caller so
     * passive Stadium effects (e.g. xy1-126 Shadow Circle cancelling Weakness)
     * can be read at damage time without giving handlers the full GameState
     * (#119).
     */
    private StadiumInPlay activeStadium;

    /**
     * Owner of {@link #attacker} — i.e. the player currently attacking. Needed
     * by leaves that emit per-owner events (e.g. {@code HealEffect} firing a
     * {@code HealedEvent} tagged with the player whose Pokemon got healed).
     * Set by the caller that builds the context; {@code null} when no leaf
     * needs it.
     */
    private Player attackerOwner;

    /**
     * Live reference to the attacker's bench (the {@code PlayerState.bench}
     * list). Travels by reference so leaves that mutate it (e.g. heal applied
     * to {@code OWN_BENCH}, or {@code DealDamageEffect(OWN_BENCH)} applying
     * splash damage) propagate to the actual game state. Defaults to an
     * empty list when no leaf needs it.
     */
    @Builder.Default
    private List<CardInPlay> attackerBench = new ArrayList<>();

    /**
     * Live bench of the defending player, in slot order. {@code null} entries
     * mark empty slots. Populated by {@link DefaultDamageCalculator} so that
     * post-damage effects like {@code DealDamageEffect(OPP_BENCH)} can apply
     * bench damage without needing the full {@code GameState} (#463).
     */
    @Builder.Default
    private List<CardInPlay> oppBench = new ArrayList<>();

    /**
     * The {@link PlayerState} that owns the attacking Pokémon (#462). Set by
     * {@code DefaultDamageCalculator} when building the context; {@code null}
     * when the pipeline is invoked without player-state context (e.g. unit tests
     * that use the convenience {@code resolveContext} overload without sides).
     * Effects that need to write to discard piles (e.g. {@code DiscardEnergyEffect})
     * read this field to find the correct discard pile.
     */
    private PlayerState attackerSide;

    /**
     * The {@link PlayerState} that owns the defending Pokémon (#462). Symmetric
     * counterpart of {@link #attackerSide}.
     */
    private PlayerState defenderSide;

    /**
     * Signals that the attack's post-damage effect requires the defending player
     * to switch their Active Pokémon with a Benched one (#464 Cat. B —
     * Whirlwind / Fling Away family). Set to {@code true} by
     * {@code ForcedSwitchEffect.applyPostDamage} when the opponent's Bench is
     * non-empty; read by {@code DefaultDamageCalculator} to populate the
     * matching flag on {@link ar.edu.utn.frc.tup.piii.engine.damage.AttackResolution}.
     */
    @Builder.Default
    private boolean needsForcedSwitch = false;

    /**
     * Deck-search spec set by {@link ar.edu.utn.frc.tup.piii.engine.effect.DeckSearchEffect}
     * during step 7 (#464 Cat. B — Frogadier, Sylveon, Xerneas, Diancie).
     * {@code null} when the attack has no deck-search effect. Propagated to
     * {@code GameState.pendingDeckSearch} by {@code DefaultAttackProcessor} so
     * the engine can pause for the player's card selection.
     */
    private DeckSearchSpec pendingDeckSearch;
}
