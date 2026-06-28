package ar.edu.utn.frc.tup.piii.engine.event;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SuddenDeathRoundStartEventTest {

    @Test
    void testEventTypeReturnsCorrectValue() {
        SuddenDeathRoundStartEvent event = new SuddenDeathRoundStartEvent(1);
        assertEquals(MatchEventType.SUDDEN_DEATH_ROUND_START, event.type());
    }

    @Test
    void testRoundNumberIsPreserved() {
        SuddenDeathRoundStartEvent event = new SuddenDeathRoundStartEvent(3);
        assertEquals(3, event.roundNumber());
    }
}
