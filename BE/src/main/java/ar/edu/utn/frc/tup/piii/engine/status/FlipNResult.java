package ar.edu.utn.frc.tup.piii.engine.status;

/**
 * Result of flipping the same coin {@code total} times in a row (#468). Carries
 * both head and tail counts so callers can branch on either outcome — DMG_TIMES_X
 * leaves multiply per heads while FLIP_PER_X variants like Malamar's "Mental
 * Trash" iterate per tails.
 *
 * @param heads number of head outcomes in the sequence
 * @param tails number of tail outcomes in the sequence
 */
public record FlipNResult(int heads, int tails) {

    public FlipNResult {
        if (heads < 0 || tails < 0) {
            throw new IllegalArgumentException("heads/tails must be non-negative");
        }
    }

    /** Total number of flips that produced this result. */
    public int total() {
        return heads + tails;
    }
}
