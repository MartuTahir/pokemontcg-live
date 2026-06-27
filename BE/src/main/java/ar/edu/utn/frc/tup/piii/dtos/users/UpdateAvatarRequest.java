package ar.edu.utn.frc.tup.piii.dtos.users;

import ar.edu.utn.frc.tup.piii.entities.AvatarType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Schema(description = "Solicitud para actualizar el avatar del usuario")
public class UpdateAvatarRequest {

    @NotNull
    @Schema(description = "Nuevo avatar", example = "FEMALE")
    private AvatarType avatar;

    @NotBlank
    @Schema(description = "Contraseña actual para confirmar identidad", example = "pikapika")
    private String currentPassword;
}
