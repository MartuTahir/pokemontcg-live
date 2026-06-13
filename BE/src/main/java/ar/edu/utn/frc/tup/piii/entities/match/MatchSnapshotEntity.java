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
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

/**
 * Serialized snapshot of the engine's {@code MatchState} for a given turn.
 *
 * <p>The {@link #payload} is opaque JSON — the snapshot deliberately holds no
 * reference to engine types so that {@code engine/*} stays a pure module
 * (ArchUnit-enforced). Serialization to / from {@code MatchState} happens in
 * the persistence layer (#126), not here.</p>
 *
 * <p>The repository contract is append-then-read-latest: writers always insert
 * a new row with the current {@link #turnNumber}; readers fetch the row with
 * the highest turn number per match. Older rows are kept for replay /
 * forensic purposes; cleanup is out of scope for #123.</p>
 */
@Entity
@Table(name = "match_snapshots")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class MatchSnapshotEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @EqualsAndHashCode.Include
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "match_id", nullable = false)
    private MatchEntity match;

    @Column(name = "turn_number", nullable = false)
    private int turnNumber;

    /**
     * Position of this snapshot inside its {@link #turnNumber}. Starts at 0
     * for the first snapshot of a turn and increments per persisted action
     * (RF-05: "persistence after every relevant action"). Together with
     * {@code turnNumber} it gives a deterministic ordering for reconstruction.
     */
    @Column(name = "seq_in_turn", nullable = false)
    private int seqInTurn;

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
