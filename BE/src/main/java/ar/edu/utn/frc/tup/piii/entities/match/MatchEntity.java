package ar.edu.utn.frc.tup.piii.entities.match;

import ar.edu.utn.frc.tup.piii.entities.UserEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

/**
 * Persisted lifecycle of a match. The {@link #status} tracks the persistence
 * phase ({@link MatchStatus}); the in-flight engine state of an ACTIVE match
 * lives in {@code MatchSnapshotEntity} as a serialized JSON payload.
 *
 * <p>{@link #version} enables JPA optimistic locking — two concurrent writes
 * to the same match (e.g. P1 acting while P2 joins) will fail-fast instead of
 * silently overwriting each other.</p>
 */
@Entity
@Table(name = "matches")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class MatchEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @EqualsAndHashCode.Include
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private MatchStatus status;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "winner_user_id")
    private UserEntity winner;

    /**
     * Why the match finished. Null until the row reaches
     * {@link MatchStatus#FINISHED}; required from then on. See
     * {@link MatchEndReason} for the rule mapping.
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "end_reason", length = 16)
    private MatchEndReason endReason;

    /**
     * Number of sudden-death rounds the match went through before someone won.
     * Zero for regular matches; greater than zero when the prize-and-knockout
     * tie of game-rules.md §RF-01f forced the players into one or more
     * 1-prize-each replays. Persisted instead of derived from the snapshot so
     * the match history list can render a "won in sudden death" badge without
     * parsing JSON.
     */
    @Column(name = "sudden_death_rounds", nullable = false)
    private int suddenDeathRounds;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    /** Set when the match transitions {@code SETUP -> ACTIVE} (both players ready). */
    @Column(name = "started_at")
    private LocalDateTime startedAt;

    /** Set when the match transitions to {@link MatchStatus#FINISHED}. */
    @Column(name = "finished_at")
    private LocalDateTime finishedAt;

    @Version
    @Column(nullable = false)
    private Long version;
}
