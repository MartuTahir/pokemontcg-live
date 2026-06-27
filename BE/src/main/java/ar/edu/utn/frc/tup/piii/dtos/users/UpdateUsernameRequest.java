package ar.edu.utn.frc.tup.piii.dtos.users;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Schema(description = "Payload para cambiar el username del usuario autenticado")
public class UpdateUsernameRequest {

    @NotBlank(message = "El username no puede estar vacío")
    @Size(min = 3, max = 20, message = "El username debe tener entre 3 y 20 caracteres")
    @Pattern(regexp = "\\S+", message = "El username no puede contener espacios")
    @Schema(description = "Nuevo username", example = "ash_ketchum")
    private String username;

    @NotBlank(message = "La contraseña actual no puede estar vacía")
    @Schema(description = "Contraseña actual, requerida para confirmar la identidad", example = "miContrasena123")
    private String currentPassword;
}
