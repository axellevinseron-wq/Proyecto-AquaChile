package cl.aquachile.backend.oferta.service;
import cl.aquachile.backend.oferta.dto.OfertaRequest;
import cl.aquachile.backend.oferta.entity.Oferta;
import cl.aquachile.backend.oferta.repository.OfertaRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class OfertaServiceTest {

    private OfertaRepository repo;
    private OfertaService service;


    // REQUEST DE PRUEBA

    private OfertaRequest request(
            boolean publicada) {

        return new OfertaRequest(

                "Analista de Operaciones",

                "Descripción profesional del cargo",

                "Puerto Montt",

                publicada,

                "OPERACIONES",

                "Logística y Distribución",

                "PRESENCIAL",

                publicada
                        ? "PUBLICADA"
                        : "BORRADOR",

                null,

                null,

                2,

                "Analizar indicadores y apoyar procesos operacionales",

                "Formación profesional y conocimientos relacionados con el cargo",

                "Seguro complementario y capacitación",

                "$1.000.000 - $1.500.000",

                null
        );
    }


    // CONFIGURACIÓN

    @BeforeEach
    void setup() {

        repo =
                mock(
                        OfertaRepository.class
                );

        service =
                new OfertaService(
                        repo
                );
    }


    // CREAR

    @Test
    void crearOfertaCompleta() {

        when(
                repo.guardar(
                        any()
                )
        ).thenAnswer(
                a ->
                        a.getArgument(0)
        );


        Oferta oferta =
                service.crear(
                        request(true)
                );


        assertAll(

                () ->
                        assertEquals(
                                "OPERACIONES",
                                oferta.categoria()
                        ),

                () ->
                        assertEquals(
                                "Logística y Distribución",
                                oferta.familiaCargo()
                        ),

                () ->
                        assertEquals(
                                "PRESENCIAL",
                                oferta.modalidad()
                        ),

                () ->
                        assertEquals(
                                "PUBLICADA",
                                oferta.estadoGestion()
                        ),

                () ->
                        assertTrue(
                                oferta.publicada()
                        ),

                () ->
                        assertEquals(
                                2,
                                oferta.cupos()
                        ),

                () ->
                        assertNotNull(
                                oferta.fechaPublicacion()
                        )
        );


        verify(
                repo
        ).guardar(
                any()
        );
    }


    // LISTAR

    @Test
    void listar() {

        when(
                repo.listar()
        ).thenReturn(
                List.of()
        );


        assertTrue(
                service
                        .listar()
                        .isEmpty()
        );
    }


    // =====================================================
    // OBTENER INEXISTENTE
    // =====================================================

    @Test
    void obtenerInexistente() {

        when(
                repo.obtener(
                        any()
                )
        ).thenReturn(
                Optional.empty()
        );


        assertThrows(
                ResponseStatusException.class,
                () ->
                        service.obtener(
                                UUID.randomUUID()
                        )
        );
    }


    // ACTUALIZAR Y CONSERVAR FECHA

    @Test
    void actualizarConservaFecha() {

        UUID id =
                UUID.randomUUID();


        LocalDate fechaAnterior =
                LocalDate.of(
                        2025,
                        1,
                        1
                );


        Oferta actual =
                new Oferta(

                        id,

                        "Analista Anterior",

                        "Descripción anterior",

                        "Puerto Montt",

                        true,

                        "OPERACIONES",

                        "Logística y Distribución",

                        "REMOTA",

                        "PUBLICADA",

                        fechaAnterior,

                        null,

                        1,

                        "Funciones anteriores",

                        "Requisitos anteriores",

                        "Beneficios anteriores",

                        "$1.000.000",

                        null
                );


        when(
                repo.obtener(id)
        ).thenReturn(
                Optional.of(actual)
        );


        when(
                repo.guardar(
                        any()
                )
        ).thenAnswer(
                a ->
                        a.getArgument(0)
        );


        Oferta actualizada =
                service.actualizar(
                        id,
                        request(true)
                );


        assertEquals(
                fechaAnterior,
                actualizada.fechaPublicacion()
        );
    }


    // ELIMINAR

    @Test
    void eliminar() {

        UUID id =
                UUID.randomUUID();


        Oferta oferta =
                new Oferta(

                        id,

                        "Operario de Planta",

                        "Descripción del cargo",

                        "Chiloé",

                        false
                );


        when(
                repo.obtener(id)
        ).thenReturn(
                Optional.of(oferta)
        );


        service.eliminar(id);


        verify(
                repo
        ).eliminar(id);
    }


    // OFERTA PUBLICADA SIN CUPOS

    @Test
    void noPermitePublicarSinVacantes() {

        OfertaRequest request =
                new OfertaRequest(

                        "Analista de Datos",

                        "Descripción del cargo",

                        "Puerto Montt",

                        true,

                        "TECNOLOGIA",

                        "Datos y Analítica",

                        "HIBRIDA",

                        "PUBLICADA",

                        null,

                        null,

                        0,

                        "Analizar información",

                        "Conocimientos de SQL",

                        "Seguro complementario",

                        "$1.200.000 - $1.500.000",

                        null
                );


        ResponseStatusException error =
                assertThrows(
                        ResponseStatusException.class,
                        () ->
                                service.crear(
                                        request
                                )
                );


        assertTrue(
                error
                        .getReason()
                        .contains(
                                "vacante"
                        )
        );
    }


    // CERRAR OFERTA SIN MOTIVO

    @Test
    void noPermiteCerrarSinMotivo() {

        OfertaRequest request =
                new OfertaRequest(

                        "Supervisor de Operaciones",

                        "Descripción profesional",

                        "Calbuco",

                        false,

                        "OPERACIONES",

                        "Producción y Operaciones",

                        "PRESENCIAL",

                        "CERRADA",

                        null,

                        null,

                        0,

                        "Supervisar operaciones",

                        "Experiencia relacionada",

                        "Seguro complementario",

                        "$1.400.000 - $1.700.000",

                        null
                );


        ResponseStatusException error =
                assertThrows(
                        ResponseStatusException.class,
                        () ->
                                service.crear(
                                        request
                                )
                );


        assertTrue(
                error
                        .getReason()
                        .contains(
                                "motivo"
                        )
        );
    }


    // CERRAR POR FALTA DE CUPOS

    @Test
    void permiteCerrarPorFaltaDeCupos() {

        OfertaRequest request =
                new OfertaRequest(

                        "Supervisor de Operaciones",

                        "Descripción profesional",

                        "Calbuco",

                        false,

                        "OPERACIONES",

                        "Producción y Operaciones",

                        "PRESENCIAL",

                        "CERRADA",

                        LocalDate.of(
                                2026,
                                11,
                                1
                        ),

                        null,

                        0,

                        "Supervisar operaciones",

                        "Experiencia relacionada",

                        "Seguro complementario",

                        "$1.400.000 - $1.700.000",

                        "SIN_CUPOS"
                );


        when(
                repo.guardar(
                        any()
                )
        ).thenAnswer(
                a ->
                        a.getArgument(0)
        );


        Oferta oferta =
                service.crear(
                        request
                );


        assertAll(

                () ->
                        assertEquals(
                                "CERRADA",
                                oferta.estadoGestion()
                        ),

                () ->
                        assertFalse(
                                oferta.publicada()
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
                        ),

                () ->
                        assertNotNull(
                                oferta.fechaCierre()
                        )
        );
    }
}
