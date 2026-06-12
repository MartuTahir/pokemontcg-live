package ar.edu.utn.frc.tup.piii.entities.match;

import ar.edu.utn.frc.tup.piii.entities.DeckEntity;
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
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * A user's participation in a match. Two rows per {@link MatchEntity}, one per
 * {@link PlayerSlot}. Each row carries the deck the user brought to the match
 * (snapshotted by reference — deck composition can mutate after the match).
 *
 * <p>Two uniqueness rules enforce the matchmaking invariants at the DB level:
 * a slot can only be taken once per match, and a user can only join a match
 * once. Both are catch-nets — the service layer should reject these earlier.</p>
 */
@Entity
@Table(
        name = "match_players",
        uniqueConstraints = {
            @UniqueConstraint(name = "uk_match_players_slot", columnNames = {"match_id", "slot"}),
            @UniqueConstraint(name = "uk_match_players_user", columnNames = {"match_id", "user_id"})
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class MatchPlayerEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @EqualsAndHashCode.Include
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "match_id", nullable = false)
    private MatchEntity match;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private UserEntity user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "deck_id", nullable = false)
    private DeckEntity deck;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 8)
    private PlayerSlot slot;
}
