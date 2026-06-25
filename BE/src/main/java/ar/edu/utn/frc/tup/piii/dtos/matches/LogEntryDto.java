package ar.edu.utn.frc.tup.piii.dtos.matches;

import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * One chronological entry of a match's append-only log
 * ({@code GET /matches/{id}/log}). {@code payload} carries the raw JSON detail
 * of the event as stored; {@code seq} is the match-wide monotonic order.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LogEntryDto {

    private long seq;
    private int turnNumber;
    private String eventType;
    private String payload;
    private LocalDateTime createdAt;
}
