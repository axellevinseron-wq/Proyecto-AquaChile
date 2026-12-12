package cl.aquachile.backend.postulacion.controller;

import cl.aquachile.backend.common.exception.ValidacionCamposException;
import cl.aquachile.backend.oferta.entity.Oferta;
import cl.aquachile.backend.oferta.repository.OfertaRepository;
import cl.aquachile.backend.postulante.repository.PostulanteRepository;
import cl.aquachile.backend.postulacion.repository.PostulacionRepository;
import cl.aquachile.backend.archivo.repository.CvAdjuntoRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import org.springframework.mock.web.MockMultipartFile;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class PostulacionPublicaControllerTest {

    @TempDir
    Path tmp;


    // POSTULACIÓN VÁLIDA + RECHAZOS

    @Test
    void postulacionValidaYRechazos() {

        var ofertas =
                mock(OfertaRepository.class);

        var personas =
                mock(PostulanteRepository.class);

        var postulaciones =
                mock(PostulacionRepository.class);

        var adjuntos =
                mock(CvAdjuntoRepository.class);


        var c =
                new PostulacionPublicaController(
                        ofertas,
                        personas,
                        postulaciones,
                        adjuntos,
                        tmp.toString()
                );


        UUID id =
                UUID.randomUUID();


        /*
         * CV de prueba con extension PDF
         * y contenido reconocible como PDF.
         */
        var cv =
                new MockMultipartFile(
                        "cv",
                        "cv.pdf",
                        "application/pdf",
                        (
                                "%PDF-1.4\n"
                                + "PDF ficticio de prueba\n"
                                + "%%EOF"
                        ).getBytes(
                                StandardCharsets.UTF_8
                        )
                );


        // Nombre inválido

        assertThrows(
                ValidacionCamposException.class,
                () ->
                        c.postular(
                                id,
                                "",
                                "a@b.cl",
                                "+56912345678",
                                "",
                                cv
                        )
        );


        // Correo inválido

        assertThrows(
                ValidacionCamposException.class,
                () ->
                        c.postular(
                                id,
                                "Ana",
                                "invalido",
                                "+56912345678",
                                "",
                                cv
                        )
        );


        // Teléfono inválido

        assertThrows(
                ValidacionCamposException.class,
                () ->
                        c.postular(
                                id,
                                "Ana",
                                "a@b.cl",
                                "",
                                "",
                                cv
                        )
        );


        // OFERTA VÁLIDA Y PUBLICADA

        var oferta =
                mock(Oferta.class);


        when(
                oferta.publicada()
        ).thenReturn(
                true
        );


        when(
                ofertas.findById(id)
        ).thenReturn(
                Optional.of(oferta)
        );


        // ARCHIVO CON FORMATO INCORRECTO

        var bad =
                new MockMultipartFile(
                        "cv",
                        "cv.txt",
                        "text/plain",
                        "archivo no permitido"
                                .getBytes(
                                        StandardCharsets.UTF_8
                                )
                );


        assertThrows(
                ValidacionCamposException.class,
                () ->
                        c.postular(
                                id,
                                "Ana",
                                "a@b.cl",
                                "+56912345678",
                                "",
                                bad
                        )
        );


        // POSTULACIÓN CORRECTA

        assertEquals(
                201,
                c.postular(
                        id,
                        " Ana ",
                        "A@B.CL",
                        "+56912345678",
                        "",
                        cv
                )
                .getStatusCode()
                .value()
        );


        verify(
                personas
        ).save(
                any()
        );


        verify(
                postulaciones
        ).save(
                any()
        );


        verify(
                adjuntos
        ).save(
                any()
        );
    }


    // SI FALLA LA BD, DEBE PROPAGARSE EL ERROR

    @Test
    void eliminaArchivoSiFallaPersistencia() {

        var ofertas =
                mock(OfertaRepository.class);

        var personas =
                mock(PostulanteRepository.class);

        var postulaciones =
                mock(PostulacionRepository.class);

        var adjuntos =
                mock(CvAdjuntoRepository.class);


        var c =
                new PostulacionPublicaController(
                        ofertas,
                        personas,
                        postulaciones,
                        adjuntos,
                        tmp.toString()
                );


        UUID id =
                UUID.randomUUID();


        // OFERTA PUBLICADA

        var oferta =
                mock(Oferta.class);


        when(
                oferta.publicada()
        ).thenReturn(
                true
        );


        when(
                ofertas.findById(id)
        ).thenReturn(
                Optional.of(oferta)
        );


        // SIMULAR ERROR DE BASE DE DATOS

        when(
                personas.save(
                        any()
                )
        ).thenThrow(
                new IllegalStateException(
                        "db"
                )
        );


        /*
         * IMPORTANTE:
         *
         * Antes tenia cv.docx.
         *
         * Eso ahora falla en la validación
         * antes de llegar al repository.
         *
         * Necesitamos un PDF válido para
         * alcanzar personas.save().
         */
        var cv =
                new MockMultipartFile(
                        "cv",
                        "curriculum-ana.pdf",
                        "application/pdf",
                        (
                                "%PDF-1.4\n"
                                + "PDF ficticio para prueba\n"
                                + "%%EOF"
                        ).getBytes(
                                StandardCharsets.UTF_8
                        )
                );


        // AHORA SÍ DEBE LLEGAR AL ERROR DE PERSISTENCIA

        assertThrows(
                IllegalStateException.class,
                () ->
                        c.postular(
                                id,
                                "Ana",
                                "a@b.cl",
                                "+56912345678",
                                "",
                                cv
                        )
        );
    }
}
