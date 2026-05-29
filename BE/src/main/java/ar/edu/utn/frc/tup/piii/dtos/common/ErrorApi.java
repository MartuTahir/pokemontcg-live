package ar.edu.utn.frc.tup.piii.dtos.common;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Error response payload.
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Schema(description = "Generic error response envelope")
public class ErrorApi {

    @Schema(description = "ISO-8601 timestamp when the error was produced",
            example = "2026-05-29T12:00:00Z")
    private String timestamp;

    @Schema(description = "HTTP status code", example = "404")
    private Integer status;

    @Schema(description = "Short error label", example = "Not Found")
    private String error;

    @Schema(description = "Human-readable explanation", example = "Card not found: xy1-999")
    private String message;
}
