package ar.edu.utn.frc.tup.piii.engine.damage;

import ar.edu.utn.frc.tup.piii.engine.action.TargetRef;
import ar.edu.utn.frc.tup.piii.engine.model.board.CardInPlay;
import ar.edu.utn.frc.tup.piii.engine.model.card.Attack;
import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import ar.edu.utn.frc.tup.piii.engine.model.state.PlayerState;
import ar.edu.utn.frc.tup.piii.engine.model.state.StadiumInPlay;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

/**
 * Named, immutable bundle of inputs passed to {@link AttackPipeline#resolveContext}
 * (RF-01c, #486). Replaces a 10-parameter positional signature that grew as new
 * leaf effects landed on the {@code feature/459} epic ({@code #460}, {@code #463},
 * {@code #462}).
 *
 * <p>Call sites build instances with a Lombok builder so they only mention the
 * fields they actually care about; the rest fall back to empty-collection or
 * {@code null} defaults that match the original method contract.</p>
 */
@Getter
@Builder
public class AttackContextInputs {

    /** Active Pokémon performing the attack. */
    private final CardInPlay attacker;

    /** Opposing active Pokémon receiving the attack. */
    private final CardInPlay defender;

    /** Attack definition being executed. */
    private final Attack attack;

    /**
     * Targets the player declared for the attack's effect text (#101).
     * Defaults to an empty list when the attack asks for none.
     */
    @Builder.Default
    private final List<TargetRef> selectedTargets = List.of();

    /** Stadium currently on the shared field, or {@code null} when none (#119). */
    private final StadiumInPlay activeStadium;

    /**
     * Player performing the attack — used by leaves that publish per-owner events
     * (#460). {@code null} when no leaf needs it.
     */
    private final Player attackerOwner;

    /**
     * Live reference to the attacker's bench (#460, #463). Defaults to an empty
     * list when no leaf needs it.
     */
    @Builder.Default
    private final List<CardInPlay> attackerBench = List.of();

    /**
     * Live bench slots of the defender (null = empty slot), needed by
     * bench-targeting post-damage effects (#463). Defaults to an empty list.
     */
    @Builder.Default
    private final List<CardInPlay> oppBench = List.of();

    /**
     * Player state that owns the attacking Pokémon — used by leaves that write to
     * the discard pile / deck / hand (#462). {@code null} when no leaf needs it.
     */
    private final PlayerState attackerSide;

    /** Player state that owns the defending Pokémon (#462). */
    private final PlayerState defenderSide;
}
