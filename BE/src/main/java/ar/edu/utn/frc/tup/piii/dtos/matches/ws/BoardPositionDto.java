package ar.edu.utn.frc.tup.piii.dtos.matches.ws;

/**
 * WS-facing mirror of the engine's {@code BoardPosition}: addresses a board
 * slot (Active or Bench) inside a player's side. {@code benchIndex} is ignored
 * (and may be {@code 0}) when {@code slot == ACTIVE}.
 */
public record BoardPositionDto(SlotDto slot, int benchIndex) {

    /** Whether the slot is the player's Active or one of their five Bench slots. */
    public enum SlotDto { ACTIVE, BENCH }
}
