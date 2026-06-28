package ar.edu.utn.frc.tup.piii.dtos.users;

import ar.edu.utn.frc.tup.piii.entities.AvatarType;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Schema(description = "Datos del usuario actualizados")
public class UserResponse {

    @Schema(description = "ID del usuario", example = "1")
    private Long id;

    @Schema(description = "Username actualizado", example = "ash_ketchum")
    private String username;

    @Schema(description = "Avatar del usuario", example = "MALE")
    private AvatarType avatar;

}
