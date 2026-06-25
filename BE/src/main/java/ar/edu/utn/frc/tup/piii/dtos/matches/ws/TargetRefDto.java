package ar.edu.utn.frc.tup.piii.dtos.matches.ws;

/**
 * WS-facing mirror of the engine's {@code TargetRef}: a card-in-play chosen as
 * target of an effect. {@code ownerSlot} picks the side of the board
 * (1 for {@code Player.ONE}, 2 for {@code Player.TWO}); {@code position}
 * picks the slot inside that side.
 */
public record TargetRefDto(int ownerSlot, BoardPositionDto position) {
}
