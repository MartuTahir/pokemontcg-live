package ar.edu.utn.frc.tup.piii.dtos.users;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Schema(description = "Payload para cambiar la contrasena del usuario autenticado")
public class UpdatePasswordRequest {

    @NotBlank(message = "La contrasena actual no puede estar vacia")
    @Schema(description = "Contrasena actual", example = "miContrasena123")
    private String currentPassword;

    @NotBlank(message = "La nueva contrasena no puede estar vacia")
    @Size(min = 8, message = "La nueva contrasena debe tener al menos 8 caracteres")
    @Schema(description = "Nueva contrasena", example = "nuevaContrasena456")
    private String newPassword;
}
