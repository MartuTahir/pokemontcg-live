package ar.edu.utn.frc.tup.piii.dtos.auth;

import ar.edu.utn.frc.tup.piii.entities.AvatarType;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Response of register (auto-login) and login. The {@code tokenType} is fixed
 * at {@code "Bearer"} so the FE can build the {@code Authorization} header
 * without hardcoding the scheme.
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Schema(description = "JWT issued after successful authentication")
public class AuthResponse {

    @Schema(description = "Signed HS256 JWT — send back as 'Authorization: Bearer <token>'",
            example = "eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiIxIn0...")
    private String token;

    @Schema(description = "Auth scheme to use in the Authorization header", example = "Bearer")
    private String tokenType;

    @Schema(description = "Token lifetime in minutes from issuance", example = "1440")
    private Long expiresInMinutes;

    @Schema(description = "Username of the authenticated user", example = "ash_ketchum")
    private String username;

    @Schema(description = "Overworld sprite chosen at registration", example = "MALE")
    private AvatarType avatar;
}
