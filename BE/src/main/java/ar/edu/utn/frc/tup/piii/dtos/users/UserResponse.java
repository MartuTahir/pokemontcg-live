package ar.edu.utn.frc.tup.piii.dtos.users;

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

    @Schema(description = "Email del usuario", example = "ash@pallet.com")
    private String email;
}
