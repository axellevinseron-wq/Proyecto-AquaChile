package cl.aquachile.backend.oferta.entity;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class OfertaTest {

    @Test
    void conservaTodosLosCamposDelAviso() {

        UUID id = UUID.randomUUID();

        LocalDate fechaPublicacion =
                LocalDate.of(
                        2026,
                        11,
                        18
                );


        Oferta oferta =
                new Oferta(

                        id,

                        "Analista de Datos",

                        "Análisis de información operacional y construcción de indicadores.",

                        "Puerto Montt",

                        true,

                        "Tecnología",

                        "Datos y Analítica",

                        "HIBRIDA",

                        "PUBLICADA",

                        fechaPublicacion,

                        null,

                        2,

                        "Analizar información, construir indicadores y generar reportes.",

                        "Conocimientos de SQL, Power BI y análisis de datos.",

                        "Seguro complementario y oportunidades de capacitación.",

                        "$1.300.000 - $1.600.000",

                        null
                );


        assertAll(

                () ->
                        assertEquals(
                                id,
                                oferta.id()
                        ),

                () ->
                        assertEquals(
                                "Analista de Datos",
                                oferta.titulo()
                        ),

                () ->
                        assertEquals(
                                "Análisis de información operacional y construcción de indicadores.",
                                oferta.descripcion()
                        ),

                () ->
                        assertEquals(
                                "Puerto Montt",
                                oferta.ubicacion()
                        ),

                () ->
                        assertTrue(
                                oferta.publicada()
                        ),

                () ->
                        assertEquals(
                                "Tecnología",
                                oferta.categoria()
                        ),

                () ->
                        assertEquals(
                                "Datos y Analítica",
                                oferta.familiaCargo()
                        ),

                () ->
                        assertEquals(
                                "HIBRIDA",
                                oferta.modalidad()
                        ),

                () ->
                        assertEquals(
                                "PUBLICADA",
                                oferta.estadoGestion()
                        ),

                () ->
                        assertEquals(
                                fechaPublicacion,
                                oferta.fechaPublicacion()
                        ),

                () ->
                        assertNull(
                                oferta.fechaCierre()
                        ),

                () ->
                        assertEquals(
                                2,
                                oferta.cupos()
                        ),

                () ->
                        assertEquals(
                                "Analizar información, construir indicadores y generar reportes.",
                                oferta.funcionesPrincipales()
                        ),

                () ->
                        assertEquals(
                                "Conocimientos de SQL, Power BI y análisis de datos.",
                                oferta.requisitos()
                        ),

                () ->
                        assertEquals(
                                "Seguro complementario y oportunidades de capacitación.",
                                oferta.beneficios()
                        ),

                () ->
                        assertEquals(
                                "$1.300.000 - $1.600.000",
                                oferta.rangoSalarial()
                        ),

                () ->
                        assertNull(
                                oferta.motivoCierre()
                        )
        );
    }


    @Test
    void constructorAnteriorMantieneCompatibilidad() {

        Oferta oferta =
                new Oferta(
                        UUID.randomUUID(),
                        "Operario de Planta",
                        "Apoyo en procesos productivos.",
                        "Chiloé",
                        false
                );


        assertAll(

                () ->
                        assertFalse(
                                oferta.publicada()
                        ),

                () ->
                        assertNull(
                                oferta.categoria()
                        ),

                () ->
                        assertNull(
                                oferta.familiaCargo()
                        ),

                () ->
                        assertNull(
                                oferta.fechaPublicacion()
                        ),

                () ->
                        assertNull(
                                oferta.fechaCierre()
                        ),

                () ->
                        assertNull(
                                oferta.rangoSalarial()
                        ),

                () ->
                        assertNull(
                                oferta.motivoCierre()
                        ),

                () ->
                        assertEquals(
                                "DESPUBLICADA",
                                oferta.estadoGestion()
                        )
        );
    }


    @Test
    void conservaOfertaCerradaPorFaltaDeCupos() {

        UUID id =
                UUID.randomUUID();

        LocalDate fechaPublicacion =
                LocalDate.of(
                        2026,
                        10,
                        20
                );

        LocalDate fechaCierre =
                LocalDate.of(
                        2026,
                        12,
                        11
                );


        Oferta oferta =
                new Oferta(

                        id,

                        "Ingeniero de Procesos",

                        "Cargo orientado a la mejora continua de procesos operacionales.",

                        "Calbuco",

                        false,

                        "Operaciones",

                        "Procesos y Mejora Continua",

                        "PRESENCIAL",

                        "CERRADA",

                        fechaPublicacion,

                        fechaCierre,

                        0,

                        "Analizar procesos y proponer mejoras.",

                        "Ingeniería Civil Industrial o carrera afín.",

                        "Seguro complementario y capacitación.",

                        "$1.500.000 - $1.850.000",

                        "SIN_CUPOS"
                );


        assertAll(

                () ->
                        assertFalse(
                                oferta.publicada()
                        ),

                () ->
                        assertEquals(
                                "CERRADA",
                                oferta.estadoGestion()
                        ),

                () ->
                        assertEquals(
                                fechaCierre,
                                oferta.fechaCierre()
                        ),

                () ->
                        assertEquals(
                                0,
                                oferta.cupos()
                        ),

                () ->
                        assertEquals(
                                "SIN_CUPOS",
                                oferta.motivoCierre()
                        )
        );
    }
}
