package ar.edu.utn.frc.tup.piii.match.snapshot;

import ar.edu.utn.frc.tup.piii.engine.model.state.Player;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Jackson-friendly projection of the shared-field {@code StadiumInPlay}: the
 * stadium card id plus the player who placed it (needed so a replaced stadium
 * goes to its owner's discard pile, RF-02).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StadiumSnapshot {

    private String cardId;
    private Player owner;
}
