package ar.edu.utn.frc.tup.piii.match;

import java.util.Optional;

/**
 * Thread-bound match identity, the bridge between the engine's
 * transport-agnostic Observer and the WebSocket broadcaster (#218).
 *
 * <p>A {@code MatchEvent} carries no {@code matchId} on purpose — the engine is
 * unaware of persistence/transport identifiers. The {@code MatchEventPublisher}
 * is a single shared bean, so a globally-registered listener cannot tell which
 * match an event belongs to. Because the engine publishes events
 * <strong>synchronously</strong>, on the same thread that runs
 * {@code GameEngine.play(...)}, the action orchestrator binds the matchId to the
 * current thread around that call and listeners read it back here. The same
 * holder serves the persistence listener (#221).</p>
 *
 * <p>This mirrors Spring's own {@code SecurityContextHolder} /
 * {@code RequestContextHolder}. It is correct only while event publication stays
 * synchronous on the play thread; {@link #require()} fails loudly if a listener
 * ever runs without a bound match, so that assumption cannot break silently.</p>
 */
public final class MatchContext {

    private static final ThreadLocal<Long> CURRENT_MATCH = new ThreadLocal<>();

    private MatchContext() {
    }

    /** Binds {@code matchId} to the current thread for the span of a play call. */
    public static void set(Long matchId) {
        CURRENT_MATCH.set(matchId);
    }

    /** @return the match bound to the current thread, or empty if none. */
    public static Optional<Long> current() {
        return Optional.ofNullable(CURRENT_MATCH.get());
    }

    /**
     * @return the match bound to the current thread
     * @throws IllegalStateException if no match is bound — a programming error
     *         (an event was published outside a {@link #set}/{@link #clear} window)
     */
    public static Long require() {
        Long matchId = CURRENT_MATCH.get();
        if (matchId == null) {
            throw new IllegalStateException(
                    "No match bound to the current thread. MatchContext.set(matchId) must wrap "
                            + "every engine call that can publish events (see MatchActionServiceImpl).");
        }
        return matchId;
    }

    /** Clears the binding. Always call in a {@code finally} to avoid thread-pool leakage. */
    public static void clear() {
        CURRENT_MATCH.remove();
    }
}
