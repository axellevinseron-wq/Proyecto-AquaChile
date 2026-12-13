package cl.aquachile.backend.common.config;

import cl.aquachile.backend.archivo.entity.CvAdjunto;
import cl.aquachile.backend.archivo.repository.CvAdjuntoRepository;
import cl.aquachile.backend.oferta.entity.Oferta;
import cl.aquachile.backend.oferta.repository.OfertaRepository;
import cl.aquachile.backend.postulante.entity.Postulante;
import cl.aquachile.backend.postulante.repository.PostulanteRepository;
import cl.aquachile.backend.postulacion.entity.Postulacion;
import cl.aquachile.backend.postulacion.repository.PostulacionRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Datos ficticios para la presentación.
 *
 * No crea usuarios ni utiliza información real.
 */
@Component
@ConditionalOnProperty(
    name = "app.seed.cv.enabled",
    havingValue = "true",
    matchIfMissing = true
)
public class DatosInicialesCv
        implements ApplicationRunner {

    private final OfertaRepository ofertas;
    private final PostulanteRepository postulantes;
    private final PostulacionRepository postulaciones;
    private final CvAdjuntoRepository adjuntos;

    private final Path uploadDir;


    public DatosInicialesCv(
            OfertaRepository ofertas,
            PostulanteRepository postulantes,
            PostulacionRepository postulaciones,
            CvAdjuntoRepository adjuntos,
            @Value("${app.upload.dir:./uploads}")
            String uploadDir) {

        this.ofertas = ofertas;
        this.postulantes = postulantes;
        this.postulaciones = postulaciones;
        this.adjuntos = adjuntos;

        this.uploadDir =
            Path.of(uploadDir)
                .toAbsolutePath()
                .normalize();
    }


    // UUID FIJO PARA DATOS DE DEMOSTRACIÓN

    private static UUID id(
            String value) {

        return UUID.nameUUIDFromBytes(
            (
                "aquachile-seed-cv-v1:"
                + value
            )
            .getBytes(
                StandardCharsets.UTF_8
            )
        );
    }


    // INICIO DEL SEED

    @Override
    public void run(
            ApplicationArguments args)
            throws Exception {

        Files.createDirectories(
            uploadDir
        );


        // OFERTAS PUBLICADAS

        crearOferta(

            "java",

            "Desarrollador Backend Java",

            "Profesional responsable del desarrollo y mantenimiento de servicios backend para plataformas internas de gestión.",

            "Puerto Montt",

            "Tecnología",

            "Desarrollo de Software",

            "HIBRIDA",

            "PUBLICADA",

            LocalDate.of(
                2026,
                11,
                1
            ),

            null,

            2,

            "Desarrollar APIs REST con Java y Spring Boot, integrar bases de datos, participar en revisiones de código y apoyar la mejora continua de los sistemas.",

            "Formación en Informática, Ingeniería o carrera afín. Conocimientos de Java, Spring Boot, SQL, Git y APIs REST.",

            "Seguro complementario, capacitación técnica, modalidad híbrida y oportunidades de desarrollo profesional.",

            "$1.500.000 - $1.900.000",

            null
        );


        crearOferta(

            "datos",

            "Analista de Datos Operacionales",

            "Profesional encargado de transformar información operacional en indicadores y reportes para apoyar la toma de decisiones.",

            "Puerto Montt",

            "Tecnología",

            "Datos y Analítica",

            "HIBRIDA",

            "PUBLICADA",

            LocalDate.of(
                2026,
                11,
                5
            ),

            null,

            2,

            "Analizar bases de datos, construir indicadores, desarrollar reportes en Power BI y apoyar análisis de procesos operacionales.",

            "Formación en Ingeniería, Informática o carrera afín. Conocimientos de SQL, Excel, Power BI y fundamentos de Python.",

            "Seguro complementario, capacitaciones, jornada híbrida y posibilidades de crecimiento interno.",

            "$1.300.000 - $1.600.000",

            null
        );


        crearOferta(

            "fullstack",

            "Desarrollador Full Stack",

            "Profesional responsable del desarrollo de aplicaciones web internas y de la integración entre interfaces React y servicios backend.",

            "Puerto Montt",

            "Tecnología",

            "Desarrollo de Software",

            "REMOTA",

            "PUBLICADA",

            LocalDate.of(
                2026,
                11,
                10
            ),

            null,

            1,

            "Desarrollar interfaces React, integrar APIs REST, mantener servicios backend y colaborar en pruebas y documentación técnica.",

            "Conocimientos de React, JavaScript, APIs REST, bases de datos relacionales y control de versiones con Git.",

            "Trabajo remoto, seguro complementario, capacitaciones y acceso a programas de desarrollo profesional.",

            "$1.400.000 - $1.800.000",

            null
        );


        // OFERTA EN BORRADOR

        crearOferta(

            "logistica-borrador",

            "Analista de Logística",

            "Cargo orientado al seguimiento de operaciones logísticas y análisis de información asociada a transporte y distribución.",

            "Puerto Montt",

            "Operaciones",

            "Logística y Distribución",

            "PRESENCIAL",

            "BORRADOR",

            null,

            null,

            2,

            "Controlar indicadores logísticos, apoyar coordinación de transporte y preparar reportes de seguimiento operacional.",

            "Formación en Ingeniería Industrial, Logística o carrera afín. Manejo de Excel y herramientas de análisis.",

            "Seguro complementario, capacitación y oportunidades de crecimiento.",

            "$1.200.000 - $1.450.000",

            null
        );


        // OFERTA DESPUBLICADA

        crearOferta(

            "abastecimiento-despublicada",

            "Analista de Abastecimiento",

            "Profesional encargado de apoyar procesos de compras, abastecimiento y seguimiento de proveedores.",

            "Puerto Montt",

            "Operaciones",

            "Abastecimiento y Compras",

            "HIBRIDA",

            "DESPUBLICADA",

            LocalDate.of(
                2026,
                10,
                20
            ),

            null,

            1,

            "Realizar seguimiento de órdenes de compra, analizar proveedores y apoyar procesos de abastecimiento.",

            "Formación en Ingeniería, Administración o carrera afín. Manejo de Excel y sistemas ERP.",

            "Seguro complementario, capacitaciones y jornada híbrida.",

            "$1.250.000 - $1.500.000",

            null
        );


        // OFERTA CERRADA POR FALTA DE CUPOS

        crearOferta(

            "procesos-cerrada",

            "Ingeniero de Procesos",

            "Profesional encargado de analizar y mejorar procesos productivos y operacionales.",

            "Calbuco",

            "Operaciones",

            "Procesos y Mejora Continua",

            "PRESENCIAL",

            "CERRADA",

            LocalDate.of(
                2026,
                10,
                15
            ),

            LocalDate.of(
                2026,
                11,
                25
            ),

            0,

            "Analizar procesos, levantar indicadores y proponer iniciativas de mejora continua.",

            "Ingeniería Civil Industrial o carrera afín. Conocimientos de gestión de procesos y análisis de indicadores.",

            "Seguro complementario, alimentación y programas de desarrollo interno.",

            "$1.500.000 - $1.850.000",

            "SIN_CUPOS"
        );


        // CANDIDATOS FICTICIOS

        crearCandidato(
            "camila",
            "Camila Torres",
            "java",
            "camila.torres@ejemplo.invalid",
            "11.111.111-1"
        );

        crearCandidato(
            "diego",
            "Diego Morales",
            "java",
            "diego.morales@ejemplo.invalid",
            "22.222.222-2"
        );

        crearCandidato(
            "valentina",
            "Valentina Rojas",
            "datos",
            "valentina.rojas@ejemplo.invalid",
            "33.333.333-3"
        );

        crearCandidato(
            "matias",
            "Matías Herrera",
            "fullstack",
            "matias.herrera@ejemplo.invalid",
            "44.444.444-4"
        );

        crearCandidato(
            "fernanda",
            "Fernanda Soto",
            "java",
            "fernanda.soto@ejemplo.invalid",
            "55.555.555-5"
        );

        crearCandidato(
            "nicolas",
            "Nicolás Pérez",
            "datos",
            "nicolas.perez@ejemplo.invalid",
            "66.666.666-6"
        );


        System.out.println(
            "[AquaChile] Datos iniciales: "
            + "ofertas y 6 postulaciones ficticias verificadas."
        );
    }


    // CREAR OFERTA

    private void crearOferta(

            String key,
            String titulo,
            String descripcion,
            String ubicacion,
            String categoria,
            String familiaCargo,
            String modalidad,
            String estadoGestion,
            LocalDate fechaPublicacion,
            LocalDate fechaCierre,
            Integer cupos,
            String funcionesPrincipales,
            String requisitos,
            String beneficios,
            String rangoSalarial,
            String motivoCierre) {


        UUID uuid =
            id(
                "oferta-" + key
            );


        boolean publicada =
            "PUBLICADA".equals(
                estadoGestion
            );


        Oferta nueva =
            new Oferta(

                uuid,

                titulo,

                descripcion,

                ubicacion,

                publicada,

                categoria,

                familiaCargo,

                modalidad,

                estadoGestion,

                fechaPublicacion,

                fechaCierre,

                cupos,

                funcionesPrincipales,

                requisitos,

                beneficios,

                rangoSalarial,

                motivoCierre
            );


        // Si no existe, la creamos.
        if (
            !ofertas.existsById(uuid)
        ) {

            ofertas.save(
                nueva
            );

            return;
        }


        // Si ya existe, recuperamos
        // la oferta guardada.
        Oferta existente =
            ofertas
                .obtener(uuid)
                .orElse(null);


        /*
        * Esto permite actualizar las ofertas
        * antiguas creadas antes de agregar
        * familiaCargo y estadoGestion.
        */
        if (
            existente != null
            &&
            (
                existente.familiaCargo()
                    == null
                ||
                existente.familiaCargo()
                    .isBlank()
            )
        ) {

            ofertas.save(
                nueva
            );
        }
    }


    // CREAR CANDIDATO

    private void crearCandidato(

            String key,

            String nombre,

            String oferta,

            String correo,

            String rut)

            throws Exception {


        UUID postulanteId =
            id(
                "postulante-" + key
            );


        UUID postulacionId =
            id(
                "postulacion-" + key
            );


        UUID archivoId =
            id(
                "archivo-" + key
            );


        // POSTULANTE

        if (
            !postulantes
                .existsById(
                    postulanteId
                )
        ) {

            postulantes.save(

                new Postulante(

                    postulanteId,

                    nombre,

                    correo,

                    "+56 9 0000 0000",

                    rut
                )
            );
        }


        // POSTULACIÓN

        if (
            !postulaciones
                .existsById(
                    postulacionId
                )
        ) {

            postulaciones.save(

                new Postulacion(

                    postulacionId,

                    id(
                        "oferta-" + oferta
                    ),

                    postulanteId,

                    "PENDIENTE"
                )
            );
        }


        // CV FICTICIO

        String filename =
            archivoId + ".pdf";


        Path destination =
            uploadDir.resolve(
                filename
            );


        if (
            !Files.isRegularFile(
                destination
            )
        ) {

            try (
                var in =
                    new ClassPathResource(
                        "seed-cvs/"
                        + key
                        + ".pdf"
                    )
                    .getInputStream()
            ) {

                Files.copy(
                    in,
                    destination,
                    StandardCopyOption
                        .REPLACE_EXISTING
                );
            }
        }


        // ADJUNTO

        if (
            adjuntos
                .findByPostulacionId(
                    postulacionId
                )
                .isEmpty()
        ) {

            adjuntos.save(

                new CvAdjunto(

                    archivoId,

                    postulacionId,

                    "CV-"
                    + key
                    + ".pdf",

                    filename, Files.readAllBytes(destination)
                )
            );
        }
    }
}