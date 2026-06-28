package ar.edu.utn.frc.tup.piii.dtos.auth;

import ar.edu.utn.frc.tup.piii.entities.AvatarType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Payload for {@code POST /api/v1/auth/register}.
 *
 * <p>Username length matches the {@code users.username} column (50 chars, unique).
 * Password upper bound is 72 because BCrypt silently truncates anything beyond
 * that — accepting longer inputs would let two distinct passwords authenticate
 * against the same hash.</p>
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Schema(description = "Credentials to create a new user")
public class RegisterRequest {

    @NotBlank(message = "El username es obligatorio")
    @Size(min = 3, max = 50, message = "El username debe tener entre 3 y 50 caracteres")
    @Schema(description = "Unique username (3-50 chars)", example = "ash_ketchum")
    private String username;

    @NotBlank(message = "El password es obligatorio")
    @Size(min = 8, max = 72, message = "El password debe tener entre 8 y 72 caracteres")
    @Schema(description = "Plain-text password (8-72 chars, hashed server-side)", example = "pikachu123")
    private String password;

    @Schema(description = "Overworld sprite chosen at registration (defaults to MALE)", example = "MALE")
    private AvatarType avatar = AvatarType.MALE;
}
