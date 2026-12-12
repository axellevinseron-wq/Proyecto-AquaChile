package cl.aquachile.backend.solicitud.dto;

import jakarta.validation.constraints.*;

import java.util.UUID;
import java.time.LocalDate;

public record SolicitudRequest(

    @NotNull(
        message = "La postulación es obligatoria"
    )
    UUID postulacionId,

    UUID evaluadorId,

    @NotBlank(
        message = "El estado es obligatorio"
    )
    @Pattern(
        regexp = "PENDIENTE|EN_PROCESO|FINALIZADA",
        message = "El estado debe ser PENDIENTE, EN_PROCESO o FINALIZADA"
    )
    String estado,

    @Size(
        max = 2000,
        message = "Las observaciones no pueden superar 2000 caracteres"
    )
    String observaciones,

    LocalDate fechaSolicitud,

    LocalDate fechaEvaluacion

) {}