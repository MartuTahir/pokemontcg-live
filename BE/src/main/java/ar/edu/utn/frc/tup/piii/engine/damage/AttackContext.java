package ar.edu.utn.frc.tup.piii.engine.damage;

import ar.edu.utn.frc.tup.piii.engine.action.TargetRef;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Attack;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import ar.edu.utn.frc.tup.piii.engine.model.state.StadiumInPlay;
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

    /** When true, the {@link AttackPipeline} stops iterating handlers. */
    @Builder.Default
    private boolean aborted = false;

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
     * The {@link PlayerState} that owns the attacking Pokémon (#462). Set by
     * {@code DefaultDamageCalculator} when building the context; {@code null}
     * when the pipeline is invoked without player-state context (e.g. unit tests
     * that use the convenience 5-argument {@code resolveContext} overload).
     * Effects that need to write to discard piles (e.g. {@code DiscardEnergyEffect})
     * read this field to find the correct discard pile.
     */
    private PlayerState attackerSide;

    /**
     * The {@link PlayerState} that owns the defending Pokémon (#462). Symmetric
     * counterpart of {@link #attackerSide}.
     */
    private PlayerState defenderSide;
}
