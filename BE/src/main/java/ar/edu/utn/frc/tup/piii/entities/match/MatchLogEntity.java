package ar.edu.utn.frc.tup.piii.entities.match;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

/**
 * Append-only event of a match. Rows are written in increasing {@link #seq}
 * order; the {@code (match_id, seq)} uniqueness guarantees no duplicate event
 * positions even under retries. The repository contract deliberately excludes
 * delete/update methods — events are immutable history.
 *
 * <p>{@link #eventType} is a free-form String for now; promote to an enum
 * during #126 when the catalog of events stabilises.</p>
 */
@Entity
@Table(
        name = "match_log",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_match_log_seq",
                columnNames = {"match_id", "seq"}
        )
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class MatchLogEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @EqualsAndHashCode.Include
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "match_id", nullable = false)
    private MatchEntity match;

    @Column(nullable = false)
    private Long seq;

    @Column(name = "turn_number", nullable = false)
    private int turnNumber;

    @Column(name = "event_type", nullable = false, length = 40)
    private String eventType;

    // No @Lob: on PostgreSQL @Lob on a String maps to a Large Object (oid),
    // which stores the JSON in pg_largeobject and reads the column as a long —
    // breaking raw SQL access and pg_dump. The payload is plain JSON in a TEXT
    // column (same convention as CardEntity.attacksJson).
    @Column(nullable = false, columnDefinition = "TEXT")
    private String payload;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
}
