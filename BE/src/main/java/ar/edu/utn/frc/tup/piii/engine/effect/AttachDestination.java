package ar.edu.utn.frc.tup.piii.engine.effect;

/**
 * Which Pokémon an {@link AttachEnergyEffect} attaches the resolved Energy to,
 * always on the attacker's own side of the board (#467).
 */
public enum AttachDestination {

    /**
     * "... attach it to this Pokémon." — the attacking Active Pokémon, no choice.
     * (Flame Charge, Energy Glide, Dig Out.)
     */
    SELF,

    /**
     * "... attach it to 1 of your Pokémon / Benched Pokémon." — the Pokémon the
     * attacker chose, read from {@code AttackContext.selectedTargets} and resolved
     * against the attacker's own Active/Bench. One Energy is attached per declared
     * target, so multi-target attacks (Geomancy's two Benched Pokémon) attach one
     * each. How those targets reach the engine is the interactive picker's concern
     * (#464). (Gather Energy, Oblivion Wing, Geomancy.)
     */
    SELECTED
}
