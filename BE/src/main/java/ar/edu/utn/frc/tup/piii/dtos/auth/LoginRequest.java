package ar.edu.utn.frc.tup.piii.dtos.auth;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Payload for {@code POST /api/v1/auth/login}.
 *
 * <p>No length bounds: legacy passwords from earlier validation rules must
 * still be able to authenticate. Length is enforced only at registration.</p>
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Schema(description = "Credentials to obtain a JWT")
public class LoginRequest {

    @NotBlank(message = "El username es obligatorio")
    @Schema(description = "Existing username", example = "ash_ketchum")
    private String username;

    @NotBlank(message = "El password es obligatorio")
    @Schema(description = "Plain-text password", example = "pikachu123")
    private String password;
}
