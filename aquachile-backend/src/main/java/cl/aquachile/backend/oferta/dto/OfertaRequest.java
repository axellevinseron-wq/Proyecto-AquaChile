package cl.aquachile.backend.oferta.dto;


import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record OfertaRequest(

        @NotBlank(
                message = "El cargo es obligatorio"
        )
        @Size(
                max = 160,
                message = "El cargo no puede superar 160 caracteres"
        )
        String titulo,


        @NotBlank(
                message = "La descripción es obligatoria"
        )
        @Size(
                max = 5000,
                message = "La descripción no puede superar 5000 caracteres"
        )
        String descripcion,


        @NotBlank(
                message = "La ubicación es obligatoria"
        )
        @Size(
                max = 160,
                message = "La ubicación no puede superar 160 caracteres"
        )
        String ubicacion,


        /*
         * Se mantiene por compatibilidad
         * con el frontend anterior.
         */
        boolean publicada,


        @NotBlank(
                message = "La categoría es obligatoria"
        )
        @Size(
                max = 160,
                message = "La categoría no puede superar 160 caracteres"
        )
        String categoria,


        // NUEVO
        @NotBlank(
                message = "La familia del cargo es obligatoria"
        )
        @Size(
                max = 160,
                message = "La familia del cargo no puede superar 160 caracteres"
        )
        String familiaCargo,


        @NotBlank(
                message = "La modalidad es obligatoria"
        )
        @Pattern(
                regexp = "(?i)PRESENCIAL|HIBRIDA|REMOTA",
                message = "La modalidad debe ser PRESENCIAL, HIBRIDA o REMOTA"
        )
        String modalidad,


        // NUEVO
        @Pattern(
                regexp = "(?i)BORRADOR|PUBLICADA|DESPUBLICADA|CERRADA",
                message = "El estado debe ser BORRADOR, PUBLICADA, DESPUBLICADA o CERRADA"
        )
        String estadoGestion,


        LocalDate fechaPublicacion,


        // NUEVO
        LocalDate fechaCierre,


        @PositiveOrZero(
                message = "Las vacantes no pueden ser negativas"
        )
        Integer cupos,


        @Size(
                max = 5000,
                message = "Las funciones no pueden superar 5000 caracteres"
        )
        String funcionesPrincipales,


        @Size(
                max = 5000,
                message = "Los requisitos no pueden superar 5000 caracteres"
        )
        String requisitos,


        @Size(
                max = 5000,
                message = "Los beneficios no pueden superar 5000 caracteres"
        )
        String beneficios,


        @Size(
                max = 200,
                message = "El rango salarial no puede superar 200 caracteres"
        )
        String rangoSalarial,


        // NUEVO
        @Pattern(
                regexp = "(?i)SIN_CUPOS|DECISION_ADMINISTRATIVA",
                message = "El motivo de cierre debe ser SIN_CUPOS o DECISION_ADMINISTRATIVA"
        )
        String motivoCierre

) {
}