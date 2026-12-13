package cl.aquachile.backend.solicitudacceso.controller;

import cl.aquachile.backend.common.exception.ValidacionCamposException;
import cl.aquachile.backend.solicitudacceso.dto.CrearSolicitudAccesoRequest;
import cl.aquachile.backend.solicitudacceso.entity.SolicitudAcceso;
import cl.aquachile.backend.solicitudacceso.repository.SolicitudAccesoRepository;

import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.security.SecureRandom;
import java.util.*;

@RestController
@RequestMapping("/api/publico/solicitudes-acceso")
public class SolicitudAccesoController {
    @org.springframework.beans.factory.annotation.Autowired(required=false)
    private cl.aquachile.backend.notificacion.service.ResendService resend;

    private static final long MAX_CV =
            10L * 1024 * 1024;

    private final SolicitudAccesoRepository repository;

    private final ObjectMapper mapper =
            new ObjectMapper();

    private final Validator validator;

    private final SecureRandom random =
            new SecureRandom();


    public SolicitudAccesoController(
            SolicitudAccesoRepository repository,
            Validator validator) {

        this.repository = repository;
        this.validator = validator;
    }


    // CREAR SOLICITUD DE ACCESO

    @PostMapping(
        consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> crear(

            @RequestPart(
                value = "datos",
                required = false
            )
            String json,

            @RequestPart(
                value = "cv",
                required = false
            )
            MultipartFile cv

    ) throws IOException {


        // 1. COMPROBAR QUE LLEGUEN LOS DATOS

        if (
            json == null ||
            json.isBlank()
        ) {

            throw new ValidacionCamposException(
                Map.of(
                    "datos",
                    "Los datos de la solicitud son obligatorios"
                )
            );
        }


        // 2. CONVERTIR JSON AL DTO

        CrearSolicitudAccesoRequest request;

        try {

            request =
                mapper.readValue(
                    json,
                    CrearSolicitudAccesoRequest.class
                );

        } catch (Exception e) {

            throw new ValidacionCamposException(
                Map.of(
                    "datos",
                    "Los datos enviados no tienen un formato válido"
                )
            );
        }


        // 3. MAPA DE ERRORES

        Map<String, String> erroresCampos =
                new LinkedHashMap<>();


        // 4. VALIDACIONES DEL DTO
        //
        // Aquí funcionan:
        //
        // @NotBlank
        // @Email
        // @Pattern
        // @Size
        //
        // definidos en CrearSolicitudAccesoRequest.java

        Set<
            ConstraintViolation<
                CrearSolicitudAccesoRequest
            >
        > erroresDto =
                validator.validate(request);


        for (
            ConstraintViolation<
                CrearSolicitudAccesoRequest
            > violation : erroresDto
        ) {

            String campo =
                    violation
                        .getPropertyPath()
                        .toString();


            // El DTO usa usuarioSolicitado,
            // pero React utiliza "usuario".
            if (
                campo.equals(
                    "usuarioSolicitado"
                )
            ) {

                campo = "usuario";
            }


            erroresCampos.putIfAbsent(
                campo,
                violation.getMessage()
            );
        }


        // 5. VALIDAR RUT
        //
        // Solo comprobamos el DV si el usuario
        // realmente escribió un RUT.
        //
        // Si viene vacío, @NotBlank ya genera
        // el mensaje correspondiente.

        if (
            request.rut() != null &&
            !request.rut().isBlank() &&
            !rutValido(request.rut())
        ) {

            erroresCampos.put(
                "rut",
                "El RUT ingresado no es válido"
            );
        }


        // 6. VALIDAR TELÉFONO

        if (
            request.telefono() != null &&
            !request.telefono().isBlank()
        ) {

            String telefonoLimpio =
                    request
                        .telefono()
                        .replaceAll(
                            "[\\s-]",
                            ""
                        );


            if (
                !telefonoLimpio.matches(
                    "\\+?\\d{8,12}"
                )
            ) {

                erroresCampos.putIfAbsent(
                    "telefono",
                    "Ingresa un teléfono válido"
                );
            }
        }


        // 7. VALIDAR USUARIO SOLICITADO

        if (
            request.usuarioSolicitado() != null &&
            !request.usuarioSolicitado().isBlank() &&
            request
                .usuarioSolicitado()
                .matches(".*\\s.*")
        ) {

            erroresCampos.putIfAbsent(
                "usuario",
                "El usuario no debe contener espacios"
            );
        }


        // 8. VALIDAR CV

        byte[] contenido =
                new byte[0];


        if (
            cv == null ||
            cv.isEmpty()
        ) {

            erroresCampos.put(
                "cv",
                "Debes adjuntar tu currículum"
            );

        } else if (
            cv.getSize() > MAX_CV
        ) {

            erroresCampos.put(
                "cv",
                "El CV no puede superar los 10 MB"
            );

        } else {

            // Leemos el archivo solamente si
            // existe y no supera 10 MB.
            contenido =
                    cv.getBytes();


            // 8.1 Comprobar contenido real de PDF

            boolean pdfValido =
                    contenido.length >= 5
                    &&
                    contenido[0] == '%'
                    &&
                    contenido[1] == 'P'
                    &&
                    contenido[2] == 'D'
                    &&
                    contenido[3] == 'F'
                    &&
                    contenido[4] == '-';


            if (!pdfValido) {

                erroresCampos.put(
                    "cv",
                    "El CV debe ser un archivo PDF válido"
                );
            }


            // 8.2 Comprobar extensión

            String original =
                    Objects.toString(
                        cv.getOriginalFilename(),
                        ""
                    );


            if (
                !original
                    .toLowerCase(Locale.ROOT)
                    .endsWith(".pdf")
            ) {

                erroresCampos.put(
                    "cv",
                    "El archivo debe tener extensión PDF"
                );
            }
        }


        // 9. SI EXISTEN ERRORES, NO GUARDAR

        if (!erroresCampos.isEmpty()) {

            throw new ValidacionCamposException(
                erroresCampos
            );
        }


        // 10. PREPARAR NOMBRE SEGURO DEL CV

        String original =
                Objects.toString(
                    cv.getOriginalFilename(),
                    "curriculum.pdf"
                );


        if (original.isBlank()) {

            original =
                "curriculum.pdf";
        }


        String nombreSeguro =
                original.replace(
                    '\\',
                    '/'
                );


        nombreSeguro =
                nombreSeguro.substring(
                    nombreSeguro
                        .lastIndexOf('/')
                    + 1
                );


        nombreSeguro =
                nombreSeguro.replaceAll(
                    "[^a-zA-Z0-9._-]",
                    "_"
                );


        // 11. GENERAR CÓDIGO DE SEGUIMIENTO

        String codigo;

        do {

            codigo =
                generarCodigo();

        } while (
            repository
                .existsByCodigoSeguimiento(
                    codigo
                )
        );


        // 12. CREAR SOLICITUD

        SolicitudAcceso solicitud =
                new SolicitudAcceso(

                    request
                        .nombre()
                        .trim(),

                    request
                        .apellido()
                        .trim(),

                    request
                        .rut()
                        .trim(),

                    request
                        .telefono()
                        .trim(),

                    request
                        .correo()
                        .trim()
                        .toLowerCase(
                            Locale.ROOT
                        ),

                    request
                        .usuarioSolicitado()
                        .trim(),

                    request
                        .motivo()
                        .trim(),

                    codigo
                );


        // 13. ADJUNTAR CV

        solicitud.adjuntarCv(
            nombreSeguro,
            contenido
        );


        // 14. GUARDAR EN POSTGRESQL

        repository.save(
            solicitud
        );


        if (resend != null) resend.enviar("SOLICITUD_ACCESO", null, "Nueva solicitud de acceso", "Nueva solicitud de acceso registrada. Consulta el sistema interno. Código: " + solicitud.getId(), solicitud.getId());

        // 15. RESPUESTA CORRECTA

        return Map.of(

            "mensaje",
            "Solicitud registrada correctamente",

            "codigoSeguimiento",
            codigo,

            "estado",
            solicitud.getEstado()
        );
    }


    // CONSULTAR ESTADO DE SOLICITUD

    @PostMapping("/consultar")
    public Map<String, Object> consultar(
            @RequestBody
            Map<String, String> datos) {


        String correo =
                Objects
                    .toString(
                        datos.get("correo"),
                        ""
                    )
                    .trim();


        String codigo =
                Objects
                    .toString(
                        datos.get(
                            "codigoSeguimiento"
                        ),
                        ""
                    )
                    .trim();


        // 16. VALIDACIONES DE CONSULTA

        Map<String, String> errores =
                new LinkedHashMap<>();


        // Correo
        if (correo.isBlank()) {

            errores.put(
                "correo",
                "El correo electrónico es obligatorio"
            );

        } else if (
            !correo.matches(
                "^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$"
            )
        ) {

            errores.put(
                "correo",
                "Ingresa un correo electrónico válido"
            );
        }


        // Código
        if (codigo.isBlank()) {

            errores.put(
                "codigo",
                "Ingresa el código de seguimiento"
            );
        }


        // Si existen errores:
        if (!errores.isEmpty()) {

            throw new ValidacionCamposException(
                errores
            );
        }


        // 17. BUSCAR SOLICITUD

        SolicitudAcceso solicitud =
                repository
                    .findByCorreoIgnoreCaseAndCodigoSeguimiento(
                        correo,
                        codigo
                    )
                    .orElseThrow(
                        () ->
                            new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Solicitud no encontrada"
                            )
                    );


        // 18. CREAR RESPUESTA

        Map<String, Object> resultado =
                new LinkedHashMap<>();


        resultado.put(
            "estado",
            solicitud.getEstado()
        );


        resultado.put(
            "fechaCreacion",
            solicitud.getFechaCreacion()
        );


        resultado.put(
            "comentarioAdministrador",
            solicitud
                .getComentarioAdministrador()
        );


        return resultado;
    }


    // VALIDAR RUT CHILENO

    private boolean rutValido(
            String rut) {


        if (rut == null) {
            return false;
        }


        String limpio =
                rut
                    .replaceAll(
                        "[.\\-\\s]",
                        ""
                    )
                    .toUpperCase(
                        Locale.ROOT
                    );


        if (
            !limpio.matches(
                "\\d{7,8}[0-9K]"
            )
        ) {

            return false;
        }


        int suma = 0;
        int factor = 2;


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
                11 - suma % 11;


        char dv =
                resto == 11
                    ? '0'
                    : resto == 10
                        ? 'K'
                        : Character.forDigit(
                            resto,
                            10
                        );


        return
            limpio.charAt(
                limpio.length() - 1
            )
            == dv;
    }


    // GENERAR CÓDIGO DE SEGUIMIENTO

    private String generarCodigo() {

        byte[] bytes =
                new byte[16];


        random.nextBytes(
            bytes
        );


        return HexFormat
                .of()
                .formatHex(bytes)
                .toUpperCase(
                    Locale.ROOT
                );
    }
}