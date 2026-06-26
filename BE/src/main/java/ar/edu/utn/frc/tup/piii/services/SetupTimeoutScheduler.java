package ar.edu.utn.frc.tup.piii.services;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Schedules per-match timeouts for the interactive RF-01a setup flow (#349).
 *
 * <p>Each setup step has a fixed deadline (15 s for coin flip / starter choice,
 * 30 s for active placement). When the deadline expires before the player acts,
 * a {@code fallback} Runnable is executed to auto-resolve the step and advance
 * the setup. Cancelling via {@link #cancel(Long)} when the player acts in time
 * is idempotent — calling it after expiry is a no-op.</p>
 */
@Service
@Slf4j
public class SetupTimeoutScheduler {

    private final ScheduledExecutorService scheduler =
            Executors.newScheduledThreadPool(4, r -> {
                Thread t = new Thread(r, "setup-timeout");
                t.setDaemon(true);
                return t;
            });

    private final ConcurrentHashMap<Long, ScheduledFuture<?>> pending =
            new ConcurrentHashMap<>();

    /**
     * Schedules {@code fallback} to run after {@code delaySeconds} seconds for
     * {@code matchId}. Any previously scheduled (uncancelled) task for the same
     * match is cancelled first.
     */
    public void schedule(Long matchId, long delaySeconds, Runnable fallback) {
        cancel(matchId);
        ScheduledFuture<?> future = scheduler.schedule(() -> {
            pending.remove(matchId);
            try {
                fallback.run();
            } catch (Exception ex) {
                log.error("Setup timeout fallback failed for match {}: {}", matchId, ex.getMessage(), ex);
            }
        }, delaySeconds, TimeUnit.SECONDS);
        pending.put(matchId, future);
        log.debug("Scheduled setup timeout for match {} in {}s", matchId, delaySeconds);
    }

    /**
     * Cancels any pending timeout for {@code matchId}. Safe to call even if no
     * timeout is scheduled or if the timeout has already fired.
     */
    public void cancel(Long matchId) {
        ScheduledFuture<?> existing = pending.remove(matchId);
        if (existing != null) {
            existing.cancel(false);
            log.debug("Cancelled setup timeout for match {}", matchId);
        }
    }
}
