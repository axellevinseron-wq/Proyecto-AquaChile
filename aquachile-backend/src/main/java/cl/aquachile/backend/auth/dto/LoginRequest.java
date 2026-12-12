package cl.aquachile.backend.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record LoginRequest(

    @NotBlank(
        message = "El correo es obligatorio"
    )
    @Email(
        message = "Ingresa un correo electrónico válido"
    )
    String correo,

    @NotBlank(
        message = "La contraseña es obligatoria"
    )
    String password

) {}
