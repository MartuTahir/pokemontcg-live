package ar.edu.utn.frc.tup.piii.engine.model.state;

import ar.edu.utn.frc.tup.piii.engine.model.card.Card;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

/**
 * The Stadium card occupying the shared field, together with the player who
 * placed it (#100). Per the rules, a replaced Stadium is discarded to <em>its
 * owner's</em> discard pile — not the current player's — so card and owner
 * must travel as one value: keeping them in separate {@code GameState} fields
 * would let them drift apart.
 *
 * <p>Immutable: replacing the Stadium means a new instance on
 * {@code GameState.sharedField}, never mutating this one.</p>
 */
@Getter
@AllArgsConstructor
@Builder
public class StadiumInPlay {

    /** The Stadium card definition sitting on the shared field (RF-02). */
    private final Card card;

    /** Player who played the Stadium; receives it in their discard pile on replacement. */
    private final Player owner;
}
