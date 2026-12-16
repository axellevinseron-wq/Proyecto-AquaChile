package cl.aquachile.backend.postulacion.controller;

import cl.aquachile.backend.archivo.repository.CvAdjuntoRepository;
import cl.aquachile.backend.common.exception.ValidacionCamposException;
import cl.aquachile.backend.notificacion.service.ResendService;
import cl.aquachile.backend.oferta.entity.Oferta;
import cl.aquachile.backend.oferta.repository.OfertaRepository;
import cl.aquachile.backend.postulante.repository.PostulanteRepository;
import cl.aquachile.backend.postulacion.repository.PostulacionRepository;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;
import java.nio.file.Path;
import java.io.IOException;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PostulacionValidacionesEftTest {
    @TempDir Path tmp;
    final OfertaRepository ofertas=mock(OfertaRepository.class);
    final PostulanteRepository personas=mock(PostulanteRepository.class);
    final PostulacionRepository postulaciones=mock(PostulacionRepository.class);
    final CvAdjuntoRepository adjuntos=mock(CvAdjuntoRepository.class);
    final UUID id=UUID.randomUUID();
    PostulacionPublicaController controlador;
    @BeforeEach void preparar(){
        controlador=new PostulacionPublicaController(ofertas,personas,postulaciones,adjuntos,tmp.toString());
    }
    private MockMultipartFile pdf(){return new MockMultipartFile("cv","cv.pdf","application/pdf",new byte[]{1,2,3});}
    private void disponible(){
        var oferta=mock(Oferta.class);
        when(oferta.publicada()).thenReturn(true);
        when(ofertas.findById(id)).thenReturn(Optional.of(oferta));
    }
    @Test void faltanCamposObligatoriosSinPersistir(){
        var ex=assertThrows(ValidacionCamposException.class,()->controlador.postular(null,null,null,null,null,null));
        assertEquals(Set.of("ofertaId","nombre","correo","telefono","cv"),ex.getErrores().keySet());
        verifyNoInteractions(ofertas,personas,postulaciones,adjuntos);
    }
    @Test void rechazaNombreTelefonoRutYArchivoExcesivo(){
        var grande=new MockMultipartFile("cv","cv.pdf","application/pdf",new byte[5_000_001]);
        var ex=assertThrows(ValidacionCamposException.class,()->controlador.postular(id,"A","correo@ejemplo.cl","12","malo",grande));
        assertEquals(Set.of("nombre","telefono","rut","cv"),ex.getErrores().keySet());
        verifyNoInteractions(ofertas,personas,postulaciones,adjuntos);
    }
    @Test void verificaDigitoDeRutYGuardaCvSinEnviarCorreoReal(){
        disponible();
        var resend=mock(ResendService.class);
        ReflectionTestUtils.setField(controlador,"resend",resend);
        for (String rut : List.of("12.345.678-5","10.000.004-0","10.000.013-K")) {
            var respuesta=controlador.postular(id," Persona de prueba "," PERSONA@EXAMPLE.TEST ","+56 9 1234 5678",rut,pdf());
            assertEquals(201,respuesta.getStatusCode().value());
            var nuevo=UUID.fromString(Objects.requireNonNull(respuesta.getBody()).get("postulacionId"));
            assertEquals("PENDIENTE",respuesta.getBody().get("estado"));
            verify(resend).postulacion(nuevo,"persona@example.test");
        }
        verify(personas,times(3)).save(argThat(p->p.nombre().equals("Persona de prueba") && p.correo().equals("persona@example.test")));
        verify(adjuntos,times(3)).save(argThat(c->Arrays.equals(c.contenido(),new byte[]{1,2,3})));
        var ex=assertThrows(ValidacionCamposException.class,()->controlador.postular(id,"Persona","persona@example.test","912345678","12.345.678-4",pdf()));
        assertTrue(ex.getErrores().containsKey("rut"));
    }
    @Test void ofertaNoDisponibleOArchivoIlegibleNoPersiste() throws Exception {
        when(ofertas.findById(id)).thenReturn(Optional.empty());
        assertEquals(404,assertThrows(ResponseStatusException.class,()->controlador.postular(id,"Persona","persona@example.test","912345678","",pdf())).getStatusCode().value());
        disponible();
        var cv=mock(MultipartFile.class);
        when(cv.getOriginalFilename()).thenReturn("cv.pdf");
        when(cv.getSize()).thenReturn(10L);
        when(cv.getBytes()).thenThrow(new IOException("prueba"));
        assertEquals(500,assertThrows(ResponseStatusException.class,()->controlador.postular(id,"Persona","persona@example.test","912345678","",cv)).getStatusCode().value());
        verifyNoInteractions(personas,postulaciones,adjuntos);
    }
}
