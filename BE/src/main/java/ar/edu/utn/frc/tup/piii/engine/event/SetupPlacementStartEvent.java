package ar.edu.utn.frc.tup.piii.engine.event;

/**
 * Signals that cards and prizes have been dealt and both players must now place
 * their Active Pokémon (RF-01a step 4, #349). Each client has 30 s.
 */
public record SetupPlacementStartEvent() implements MatchEvent {

    @Override
    public MatchEventType type() {
        return MatchEventType.SETUP_PLACEMENT_START;
    }
}
