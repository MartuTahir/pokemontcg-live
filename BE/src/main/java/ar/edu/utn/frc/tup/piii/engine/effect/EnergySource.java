package ar.edu.utn.frc.tup.piii.engine.effect;

/**
 * Where an {@link AttachEnergyEffect} pulls the Energy card from before attaching
 * it. Each value maps to a zone of the attacker's {@code PlayerState} and to the
 * XY1 phrasing that selects it (#467).
 */
public enum EnergySource {

    /**
     * "Search your deck for a [type] Energy card and attach it ..." — scans the
     * whole deck for a matching basic Energy; the deck is shuffled afterward.
     * (Flame Charge, Energy Glide, Gather Energy, Geomancy.)
     */
    DECK_SEARCH,

    /**
     * "Discard the top card of your deck. If that card is a [type] Energy, attach
     * it ..." — looks only at the top card; a non-matching card goes to the
     * discard pile and nothing is attached. No shuffle. (Dig Out.)
     */
    DECK_TOP,

    /**
     * "Attach a [type] Energy card from your discard pile to ..." — takes a
     * matching basic Energy out of the discard pile. (Oblivion Wing, Seafaring.)
     */
    DISCARD
}
