package cl.aquachile.backend.solicitudacceso.dto;

import jakarta.validation.constraints.*;

public record CrearSolicitudAccesoRequest(

    @NotBlank(
        message = "El nombre es obligatorio"
    )
    @Size(
        max = 100,
        message = "El nombre no puede superar 100 caracteres"
    )
    String nombre,

    @NotBlank(
        message = "El apellido es obligatorio"
    )
    @Size(
        max = 100,
        message = "El apellido no puede superar 100 caracteres"
    )
    String apellido,

    @NotBlank(
        message = "El RUT es obligatorio"
    )
    String rut,

    @NotBlank(
        message = "El teléfono es obligatorio"
    )
    @Pattern(
        regexp = "^\\+?[0-9\\s-]{8,18}$",
        message = "Ingresa un teléfono válido"
    )
    String telefono,

    @NotBlank(
        message = "El correo es obligatorio"
    )
    @Email(
        message = "Ingresa un correo electrónico válido"
    )
    String correo,

    @NotBlank(
        message = "El usuario solicitado es obligatorio"
    )
    @Pattern(
        regexp = "^\\S+$",
        message = "El usuario no debe contener espacios"
    )
    String usuarioSolicitado,

    @NotBlank(
        message = "El motivo es obligatorio"
    )
    @Size(
        min = 10,
        max = 2000,
        message = "El motivo debe tener entre 10 y 2000 caracteres"
    )
    String motivo

) {}
