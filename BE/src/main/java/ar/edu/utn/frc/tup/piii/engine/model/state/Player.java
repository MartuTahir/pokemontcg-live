package ar.edu.utn.frc.tup.piii.engine.model.state;

/**
 * Identifies a participant within a match. A {@code Player} is a User's
 * participation in a specific match, never the User itself (see docs/product.md).
 */
public enum Player {

    ONE,
    TWO;

    /**
     * The other player from this one's perspective.
     *
     * @return {@link #TWO} when called on {@link #ONE} and vice versa
     */
    public Player opponent() {
        return this == ONE ? TWO : ONE;
    }
}
