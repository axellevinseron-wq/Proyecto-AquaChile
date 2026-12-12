package cl.aquachile.backend.postulacion.controller;

import cl.aquachile.backend.archivo.entity.CvAdjunto;
import cl.aquachile.backend.archivo.repository.CvAdjuntoRepository;
import cl.aquachile.backend.common.exception.ValidacionCamposException;
import cl.aquachile.backend.oferta.repository.OfertaRepository;
import cl.aquachile.backend.postulante.entity.Postulante;
import cl.aquachile.backend.postulante.repository.PostulanteRepository;
import cl.aquachile.backend.postulacion.entity.Postulacion;
import cl.aquachile.backend.postulacion.repository.PostulacionRepository;

import jakarta.transaction.Transactional;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;

@RestController
@RequestMapping("/api/publico/postulaciones")
public class PostulacionPublicaController {

    // Tamaño máximo permitido para el CV: 5 MB
    private static final long MAX_CV_BYTES = 5_000_000;

    private final OfertaRepository ofertas;
    private final PostulanteRepository postulantes;
    private final PostulacionRepository postulaciones;
    private final CvAdjuntoRepository adjuntos;

    // Carpeta principal donde se guardarán los CV
    private final Path root;


    public PostulacionPublicaController(
            OfertaRepository ofertas,
            PostulanteRepository postulantes,
            PostulacionRepository postulaciones,
            CvAdjuntoRepository adjuntos,
            @Value("${app.upload.dir:./uploads}") String dir) {

        this.ofertas = ofertas;
        this.postulantes = postulantes;
        this.postulaciones = postulaciones;
        this.adjuntos = adjuntos;

        this.root =
                Path.of(dir)
                    .toAbsolutePath()
                    .normalize();
    }


    @PostMapping(
        consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    @Transactional
    public ResponseEntity<Map<String, String>> postular(

            @RequestParam(required = false)
            UUID ofertaId,

            @RequestParam(
                required = false,
                defaultValue = ""
            )
            String nombre,

            @RequestParam(
                required = false,
                defaultValue = ""
            )
            String correo,

            @RequestParam(
                required = false,
                defaultValue = ""
            )
            String telefono,

            @RequestParam(
                required = false,
                defaultValue = ""
            )
            String rut,

            @RequestParam(
                value = "cv",
                required = false
            )
            MultipartFile cv) {


        /*
         * =========================================
         * 1. CREAR MAPA DE ERRORES
         * =========================================
         *
         * Aquí guardaremos:
         *
         * nombre -> mensaje
         * correo -> mensaje
         * telefono -> mensaje
         * rut -> mensaje
         * cv -> mensaje
         *
         */

        Map<String, String> errores =
                new LinkedHashMap<>();


        /*
         * =========================================
         * 2. LIMPIAR DATOS RECIBIDOS
         * =========================================
         */

        String nombreLimpio =
                Objects
                    .toString(nombre, "")
                    .trim();

        String correoLimpio =
                Objects
                    .toString(correo, "")
                    .trim()
                    .toLowerCase(Locale.ROOT);

        String telefonoLimpio =
                Objects
                    .toString(telefono, "")
                    .trim();

        String rutLimpio =
                Objects
                    .toString(rut, "")
                    .trim();


        /*
         * =========================================
         * 3. VALIDAR OFERTA
         * =========================================
         */

        if (ofertaId == null) {

            errores.put(
                "ofertaId",
                "La oferta es obligatoria"
            );
        }


        /*
         * =========================================
         * 4. VALIDAR NOMBRE
         * =========================================
         */

        if (nombreLimpio.isBlank()) {

            errores.put(
                "nombre",
                "El nombre completo es obligatorio"
            );

        } else if (
            nombreLimpio.length() < 3
        ) {

            errores.put(
                "nombre",
                "Ingresa un nombre completo válido"
            );
        }


        /*
         * =========================================
         * 5. VALIDAR CORREO
         * =========================================
         */

        if (correoLimpio.isBlank()) {

            errores.put(
                "correo",
                "El correo electrónico es obligatorio"
            );

        } else if (
            !correoLimpio.matches(
                "^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$"
            )
        ) {

            errores.put(
                "correo",
                "Ingresa un correo electrónico válido"
            );
        }


        /*
         * =========================================
         * 6. VALIDAR TELÉFONO
         * =========================================
         */

        if (telefonoLimpio.isBlank()) {

            errores.put(
                "telefono",
                "El teléfono es obligatorio"
            );

        } else {

            String telefonoSinEspacios =
                    telefonoLimpio
                        .replaceAll(
                            "[\\s-]",
                            ""
                        );

            if (
                !telefonoSinEspacios.matches(
                    "\\+?\\d{8,12}"
                )
            ) {

                errores.put(
                    "telefono",
                    "Ingresa un teléfono válido"
                );
            }
        }


        /*
         * =========================================
         * 7. VALIDAR RUT
         * =========================================
         *
         * En tu formulario el RUT es opcional.
         *
         * Por eso:
         * - vacío = permitido
         * - escrito = debe ser válido
         */

        if (
            !rutLimpio.isBlank() &&
            !rutValido(rutLimpio)
        ) {

            errores.put(
                "rut",
                "El RUT ingresado no es válido"
            );
        }


        /*
         * =========================================
         * 8. VALIDAR CV
         * =========================================
         */

        String nombreOriginal =
                cv == null
                    ? ""
                    : Objects.toString(
                        cv.getOriginalFilename(),
                        ""
                    );

        String nombreMinuscula =
                nombreOriginal.toLowerCase(
                    Locale.ROOT
                );


        if (
            cv == null ||
            cv.isEmpty()
        ) {

            errores.put(
                "cv",
                "Debes adjuntar tu currículum"
            );

        } else if (
            cv.getSize() > MAX_CV_BYTES
        ) {

            errores.put(
                "cv",
                "El currículum no puede superar los 5 MB"
            );

        } else if (
            !nombreMinuscula.endsWith(
                ".pdf"
            )
        ) {

            errores.put(
                "cv",
                "El currículum debe estar en formato PDF"
            );
        }


        /*
         * =========================================
         * 9. SI HAY ERRORES, DETENER
         * =========================================
         */

        if (!errores.isEmpty()) {

            throw new ValidacionCamposException(
                errores
            );
        }


        /*
         * =========================================
         * 10. COMPROBAR QUE LA OFERTA EXISTA
         * =========================================
         *
         * Además debe estar publicada.
         */

        if (
            ofertas
                .findById(ofertaId)
                .filter(
                    oferta ->
                        oferta.publicada()
                )
                .isEmpty()
        ) {

            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "La oferta seleccionada ya no está disponible"
            );
        }


        /*
         * =========================================
         * 11. EXTENSIÓN DEL ARCHIVO
         * =========================================
         *
         * Frontend y backend ahora aceptan PDF.
         */

        String extension = ".pdf";


        /*
         * =========================================
         * 12. CREAR IDS UNICOS
         * =========================================
         */

        UUID postulanteId =
                UUID.randomUUID();

        UUID postulacionId =
                UUID.randomUUID();

        UUID archivoId =
                UUID.randomUUID();


        /*
         * =========================================
         * 13. CREAR RUTA PRIVADA
         * =========================================
         *
         * uploads/
         *    postulanteId/
         *       postulacionId/
         *          archivoId.pdf
         */

        String rutaRelativa =
                postulanteId
                + "/"
                + postulacionId
                + "/"
                + archivoId
                + extension;


        Path destino =
                root
                    .resolve(rutaRelativa)
                    .normalize();


        /*
         * Comprobacion adicional de seguridad.
         *
         * El archivo debe quedar dentro de
         * la carpeta uploads.
         */

        if (!destino.startsWith(root)) {

            throw new ResponseStatusException(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "No se pudo preparar la ruta privada del CV"
            );
        }


        /*
         * =========================================
         * 14. GUARDAR CV EN DISCO
         * =========================================
         */

        try {

            Files.createDirectories(
                destino.getParent()
            );


            try (
                var stream =
                    cv.getInputStream()
            ) {

                Files.copy(
                    stream,
                    destino
                );
            }


        } catch (IOException ex) {

            throw new ResponseStatusException(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "No se pudo almacenar el CV"
            );
        }


        /*
         * =========================================
         * 15. GUARDAR EN POSTGRESQL
         * =========================================
         */

        try {

            /*
             * Crear postulante
             */

            Postulante postulante =
                    new Postulante(
                        postulanteId,
                        nombreLimpio,
                        correoLimpio,
                        telefonoLimpio,
                        rutLimpio
                    );

            postulantes.save(
                postulante
            );


            /*
             * Crear postulación
             */

            Postulacion postulacion =
                    new Postulacion(
                        postulacionId,
                        ofertaId,
                        postulanteId,
                        "PENDIENTE"
                    );

            postulaciones.save(
                postulacion
            );


            /*
             * Limitar nombre original
             * a máximo 200 caracteres.
             */

            String nombreArchivo =
                    nombreOriginal.substring(
                        0,
                        Math.min(
                            nombreOriginal.length(),
                            200
                        )
                    );


            /*
             * Guardar referencia al CV
             */

            CvAdjunto adjunto =
                    new CvAdjunto(
                        archivoId,
                        postulacionId,
                        nombreArchivo,
                        rutaRelativa
                    );

            adjuntos.save(
                adjunto
            );


        } catch (RuntimeException ex) {

            /*
             * Si falla PostgreSQL después de
             * guardar físicamente el CV,
             * eliminamos el archivo.
             */

            try {

                Files.deleteIfExists(
                    destino
                );

            } catch (IOException ignored) {
            }


            throw ex;
        }


        /*
         * =========================================
         * 16. RESPUESTA CORRECTA
         * =========================================
         */

        return ResponseEntity
                .status(
                    HttpStatus.CREATED
                )
                .body(
                    Map.of(
                        "postulacionId",
                        postulacionId.toString(),

                        "estado",
                        "PENDIENTE"
                    )
                );
    }


    /*
     * =============================================
     * 17. VALIDACIÓN DEL RUT
     * =============================================
     */

    private boolean rutValido(
            String rut) {

        if (rut == null) {
            return false;
        }


        /*
         * 12.345.678-5
         *
         * pasa a:
         *
         * 123456785
         */

        String limpio =
                rut
                    .replaceAll(
                        "[.\\-\\s]",
                        ""
                    )
                    .toUpperCase(
                        Locale.ROOT
                    );


        /*
         * Debe contener:
         *
         * 7 u 8 números
         * +
         * dígito verificador
         */

        if (
            !limpio.matches(
                "\\d{7,8}[0-9K]"
            )
        ) {

            return false;
        }


        int suma = 0;
        int factor = 2;


        /*
         * Recorremos desde la derecha
         * sin incluir el dígito verificador.
         */

        for (
            int i =
                limpio.length() - 2;

            i >= 0;

            i--
        ) {

            suma +=
                Character.digit(
                    limpio.charAt(i),
                    10
                )
                * factor;


            factor =
                factor == 7
                    ? 2
                    : factor + 1;
        }


        int resto =
                11 - (
                    suma % 11
                );


        char digitoVerificador;


        if (resto == 11) {

            digitoVerificador = '0';

        } else if (resto == 10) {

            digitoVerificador = 'K';

        } else {

            digitoVerificador =
                    Character.forDigit(
                        resto,
                        10
                    );
        }


        return
            limpio.charAt(
                limpio.length() - 1
            )
            ==
            digitoVerificador;
    }
}
