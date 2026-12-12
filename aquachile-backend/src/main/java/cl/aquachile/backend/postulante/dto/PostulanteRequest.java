package cl.aquachile.backend.postulante.dto;

import jakarta.validation.constraints.*;

public record PostulanteRequest(

    @NotBlank(
        message = "El nombre es obligatorio"
    )
    @Size(
        min = 3,
        max = 150,
        message = "El nombre debe tener entre 3 y 150 caracteres"
    )
    String nombre,

    @NotBlank(
        message = "El correo es obligatorio"
    )
    @Email(
        message = "Ingresa un correo electrónico válido"
    )
    @Size(
        max = 200,
        message = "El correo no puede superar 200 caracteres"
    )
    String correo,

    @Pattern(
        regexp = "^$|^\\+?[0-9\\s-]{8,18}$",
        message = "Ingresa un teléfono válido"
    )
    String telefono,

    @Size(
        max = 20,
        message = "El RUT no puede superar 20 caracteres"
    )
    String rut

) {}
