package cl.aquachile.backend.solicitudacceso.controller;

import cl.aquachile.backend.common.exception.ValidacionCamposException;
import cl.aquachile.backend.solicitudacceso.entity.SolicitudAcceso;
import cl.aquachile.backend.solicitudacceso.repository.SolicitudAccesoRepository;
import cl.aquachile.backend.usuario.dto.CrearUsuarioRequest;
import cl.aquachile.backend.usuario.entity.Rol;
import cl.aquachile.backend.usuario.service.UsuarioService;

import jakarta.validation.Validation;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class SolicitudAccesoFlujoTest {

    final SolicitudAccesoRepository repo =
            mock(SolicitudAccesoRepository.class);

    final UsuarioService usuarios =
            mock(UsuarioService.class);

    final SolicitudAccesoAdminController admin =
            new SolicitudAccesoAdminController(
                    repo,
                    usuarios
            );


    final SolicitudAcceso s =
            new SolicitudAcceso(
                    "Ana",
                    "Prueba",
                    "12.345.678-5",
                    "+56912345678",
                    "ana@example.test",
                    "ana",
                    "Evaluar",
                    "CODIGO"
            );


    /*
     * Sigue siendo un PDF válido para
     * las validaciones actuales porque
     * comienza con %PDF-
     */
    final byte[] pdf =
            "%PDF-1.4 prueba"
                    .getBytes(
                            java.nio.charset.StandardCharsets.UTF_8
                    );


    /*
     * CAMBIO:
     * "Evaluar" era demasiado corto
     * para la nueva validación del motivo.
     */
    final String json =
            """
            {
              "nombre":"Ana",
              "apellido":"Prueba",
              "rut":"12.345.678-5",
              "telefono":"+56912345678",
              "correo":"ANA@example.test",
              "usuarioSolicitado":"ana",
              "motivo":"Necesito acceso para gestionar evaluaciones"
            }
            """;


    @BeforeEach
    void preparar() {

        when(
                repo.findById(
                        s.getId()
                )
        ).thenReturn(
                Optional.of(s)
        );


        when(
                repo.save(
                        any(
                                SolicitudAcceso.class
                        )
                )
        ).thenAnswer(
                i -> i.getArgument(0)
        );
    }


    MockMultipartFile archivo(
            String nombre,
            byte[] bytes) {

        return new MockMultipartFile(
                "cv",
                nombre,
                "application/pdf",
                bytes
        );
    }


    /*
     * Se mantiene.
     *
     * Sirve para errores HTTP como:
     * 400 administrativos
     * 404
     * 409
     */
    void error(
            HttpStatus estado,
            org.junit.jupiter.api.function.Executable accion) {

        assertEquals(
                estado,

                assertThrows(
                        ResponseStatusException.class,
                        accion
                ).getStatusCode()
        );
    }


    /*
     * NUEVO.
     *
     * Se utiliza para errores de
     * validación específicos por campo.
     */
    void errorCampos(
            org.junit.jupiter.api.function.Executable accion) {

        assertThrows(
                ValidacionCamposException.class,
                accion
        );
    }


    @Test
    void registrarYConsultar()
            throws Exception {

        try (
                var factory =
                        Validation
                                .buildDefaultValidatorFactory()
        ) {

            var publico =
                    new SolicitudAccesoController(
                            repo,
                            factory.getValidator()
                    );


            when(
                    repo.existsByCodigoSeguimiento(
                            anyString()
                    )
            ).thenReturn(
                    true,
                    false
            );


            var resultado =
                    publico.crear(
                            json,
                            archivo(
                                    "../mi cv.pdf",
                                    pdf
                            )
                    );


            var captor =
                    org.mockito.ArgumentCaptor
                            .forClass(
                                    SolicitudAcceso.class
                            );


            verify(
                    repo
            ).save(
                    captor.capture()
            );


            var guardada =
                    captor.getValue();


            assertEquals(
                    "ana@example.test",
                    guardada.getCorreo()
            );


            assertEquals(
                    "mi_cv.pdf",
                    guardada.getCvNombre()
            );


            assertArrayEquals(
                    pdf,
                    guardada.getCvPdf()
            );


            assertEquals(
                    "PENDIENTE",
                    resultado.get("estado")
            );


            assertEquals(
                    guardada.getCodigoSeguimiento(),
                    resultado.get(
                            "codigoSeguimiento"
                    )
            );


            assertEquals(
                    32,
                    guardada
                            .getCodigoSeguimiento()
                            .length()
            );


            when(
                    repo
                            .findByCorreoIgnoreCaseAndCodigoSeguimiento(
                                    guardada.getCorreo(),
                                    guardada.getCodigoSeguimiento()
                            )
            ).thenReturn(
                    Optional.of(
                            guardada
                    )
            );


            var consulta =
                    publico.consultar(
                            Map.of(
                                    "correo",
                                    guardada.getCorreo(),

                                    "codigoSeguimiento",
                                    guardada.getCodigoSeguimiento()
                            )
                    );


            assertEquals(
                    "PENDIENTE",
                    consulta.get("estado")
            );


            assertFalse(
                    consulta.containsKey(
                            "cvPdf"
                    )
            );


            /*
             * CAMBIO:
             * Si faltan correo y código,
             * ahora es error de campos.
             */
            errorCampos(
                    () ->
                            publico.consultar(
                                    Map.of()
                            )
            );


            /*
             * Seguimos probando también
             * un verdadero 404.
             */
            error(
                    HttpStatus.NOT_FOUND,
                    () ->
                            publico.consultar(
                                    Map.of(
                                            "correo",
                                            "noexiste@example.test",

                                            "codigoSeguimiento",
                                            "CODIGO-INEXISTENTE"
                                    )
                            )
            );
        }
    }


    @Test
    void rechazarDatosInvalidos() {

        try (
                var factory =
                        Validation
                                .buildDefaultValidatorFactory()
        ) {

            var c =
                    new SolicitudAccesoController(
                            repo,
                            factory.getValidator()
                    );


            for (
                    String datos :
                    List.of(

                            "{",

                            "{}",

                            json.replace(
                                    "12.345.678-5",
                                    "12.345.678-0"
                            ),

                            json.replace(
                                    "12.345.678-5",
                                    "abc"
                            ),

                            json.replace(
                                    "+56912345678",
                                    "abc"
                            ),

                            json.replace(
                                    "\"ana\"",
                                    "\"ana prueba\""
                            )
                    )
            ) {

                /*
                 * CAMBIO:
                 * Estas validaciones ahora
                 * lanzan ValidacionCamposException.
                 */
                errorCampos(
                        () ->
                                c.crear(
                                        datos,
                                        archivo(
                                                "cv.pdf",
                                                pdf
                                        )
                                )
                );
            }


            errorCampos(
                    () ->
                            c.crear(
                                    json,
                                    archivo(
                                            "cv.pdf",
                                            new byte[0]
                                    )
                            )
            );


            errorCampos(
                    () ->
                            c.crear(
                                    json,
                                    archivo(
                                            "cv.pdf",
                                            new byte[
                                                    10
                                                    * 1024
                                                    * 1024
                                                    + 1
                                            ]
                                    )
                            )
            );


            errorCampos(
                    () ->
                            c.crear(
                                    json,
                                    archivo(
                                            "cv.pdf",
                                            "no es pdf"
                                                    .getBytes()
                                    )
                            )
            );


            errorCampos(
                    () ->
                            c.crear(
                                    json,
                                    archivo(
                                            "cv.txt",
                                            pdf
                                    )
                            )
            );


            verify(
                    repo,
                    never()
            ).save(
                    any()
            );
        }
    }


    /*
     * DESDE AQUÍ HACIA ABAJO
     * NO CAMBIAMOS LA LÓGICA.
     */


    @Test
    void listarComentarDescargarYRechazar() {

        when(
                repo.findAll()
        ).thenReturn(
                List.of(s)
        );


        assertEquals(
                s.getId(),
                admin.listar()
                        .getFirst()
                        .id()
        );


        assertEquals(
                "Respuesta",

                admin.comentar(
                        s.getId(),

                        new SolicitudAccesoAdminController
                                .ComentarioRequest(
                                        " Respuesta "
                                )
                )
                .comentarioAdministrador()
        );


        error(
                HttpStatus.BAD_REQUEST,
                () ->
                        admin.comentar(
                                s.getId(),

                                new SolicitudAccesoAdminController
                                        .ComentarioRequest(
                                                " "
                                        )
                        )
        );


        error(
                HttpStatus.BAD_REQUEST,
                () ->
                        admin.comentar(
                                s.getId(),

                                new SolicitudAccesoAdminController
                                        .ComentarioRequest(
                                                "x".repeat(
                                                        4001
                                                )
                                        )
                        )
        );


        error(
                HttpStatus.NOT_FOUND,
                () ->
                        admin.descargarCv(
                                s.getId()
                        )
        );


        s.adjuntarCv(
                "cv.pdf",
                pdf
        );


        assertArrayEquals(
                pdf,
                admin
                        .descargarCv(
                                s.getId()
                        )
                        .getBody()
        );


        assertEquals(
                "RECHAZADA",

                admin.estado(
                        s.getId(),

                        new SolicitudAccesoAdminController
                                .EstadoRequest(
                                        "RECHAZADA"
                                )
                )
                .estado()
        );


        error(
                HttpStatus.CONFLICT,
                () ->
                        admin.aprobar(
                                s.getId(),

                                new SolicitudAccesoAdminController
                                        .AprobarRequest(
                                                Rol.EVALUADOR
                                        )
                        )
        );


        error(
                HttpStatus.BAD_REQUEST,
                () ->
                        admin.estado(
                                s.getId(),

                                new SolicitudAccesoAdminController
                                        .EstadoRequest(
                                                "ACEPTADA"
                                        )
                        )
        );


        error(
                HttpStatus.BAD_REQUEST,
                () ->
                        admin.estado(
                                s.getId(),

                                new SolicitudAccesoAdminController
                                        .EstadoRequest(
                                                "INVALIDO"
                                        )
                        )
        );


        error(
                HttpStatus.NOT_FOUND,
                () ->
                        admin.descargarCv(
                                UUID.randomUUID()
                        )
        );
    }


    @Test
    void aprobarCuentaYProtegerRoles() {

        error(
                HttpStatus.BAD_REQUEST,
                () ->
                        admin.aprobar(
                                s.getId(),
                                null
                        )
        );


        error(
                HttpStatus.BAD_REQUEST,
                () ->
                        admin.aprobar(
                                s.getId(),

                                new SolicitudAccesoAdminController
                                        .AprobarRequest(
                                                Rol.ADMIN
                                        )
                        )
        );


        when(
                usuarios.existePorCorreo(
                        s.getCorreo()
                )
        ).thenReturn(
                true,
                false
        );


        var solicitud =
                new SolicitudAccesoAdminController
                        .AprobarRequest(
                                Rol.EVALUADOR
                        );


        error(
                HttpStatus.CONFLICT,
                () ->
                        admin.aprobar(
                                s.getId(),
                                solicitud
                        )
        );


        var respuesta =
                admin.aprobar(
                        s.getId(),
                        solicitud
                );


        assertEquals(
                "ACEPTADA",
                respuesta
                        .solicitud()
                        .estado()
        );


        assertEquals(
                32,
                respuesta
                        .passwordTemporal()
                        .length()
        );


        verify(
                usuarios
        ).crear(
                new CrearUsuarioRequest(

                        "Ana Prueba",

                        s.getCorreo(),

                        respuesta
                                .passwordTemporal(),

                        Rol.EVALUADOR
                )
        );


        error(
                HttpStatus.CONFLICT,
                () ->
                        admin.estado(
                                s.getId(),

                                new SolicitudAccesoAdminController
                                        .EstadoRequest(
                                                "PENDIENTE"
                                        )
                        )
        );
    }
}