package ar.edu.utn.frc.tup.piii.engine.event;

public record SuddenDeathRoundStartEvent(int roundNumber) implements MatchEvent {
    @Override
    public MatchEventType type() {
        return MatchEventType.SUDDEN_DEATH_ROUND_START;
    }
}
