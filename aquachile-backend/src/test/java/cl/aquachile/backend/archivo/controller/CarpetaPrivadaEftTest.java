package cl.aquachile.backend.archivo.controller;

import cl.aquachile.backend.archivo.entity.*;
import cl.aquachile.backend.archivo.repository.*;
import cl.aquachile.backend.postulacion.entity.Postulacion;
import cl.aquachile.backend.postulacion.repository.PostulacionRepository;
import cl.aquachile.backend.postulante.entity.Postulante;
import cl.aquachile.backend.postulante.repository.PostulanteRepository;
import cl.aquachile.backend.solicitud.repository.SolicitudRepository;
import cl.aquachile.backend.usuario.entity.*;
import cl.aquachile.backend.usuario.repository.UsuarioRepository;
import org.apache.pdfbox.pdmodel.*;
import org.junit.jupiter.api.*;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CarpetaPrivadaEftTest {
    final UUID id=UUID.randomUUID(), oferta=UUID.randomUUID(), persona=UUID.randomUUID(), evaluador=UUID.randomUUID();
    final DocumentoCarpetaRepository docs=mock(DocumentoCarpetaRepository.class);
    final PostulacionRepository posts=mock(PostulacionRepository.class);
    final PostulanteRepository personas=mock(PostulanteRepository.class);
    final CvAdjuntoRepository cvs=mock(CvAdjuntoRepository.class);
    final UsuarioRepository usuarios=mock(UsuarioRepository.class);
    final SolicitudRepository solicitudes=mock(SolicitudRepository.class);
    final CarpetaController controller=new CarpetaController(docs,posts,personas,cvs);
    @BeforeEach void preparar(){
        ReflectionTestUtils.setField(controller,"usuarios",usuarios);
        ReflectionTestUtils.setField(controller,"solicitudes",solicitudes);
        when(posts.findById(id)).thenReturn(Optional.of(new Postulacion(id,oferta,persona,"PENDIENTE")));
        when(docs.save(any(DocumentoCarpeta.class))).thenAnswer(inv->inv.getArgument(0));
    }
    @AfterEach void limpiar(){SecurityContextHolder.clearContext();}
    void autenticar(String rol){
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken("prueba@example.test","",List.of(new SimpleGrantedAuthority("ROLE_"+rol))));
    }
    @Test void jefaturaPuedeConsultarDocumentosYDescargar(){
        autenticar("ADMIN");
        when(personas.findById(persona)).thenReturn(Optional.of(new Postulante(persona,"Persona ficticia","p@example.test","","")));
        when(cvs.findByPostulacionId(id)).thenReturn(Optional.of(new CvAdjunto(UUID.randomUUID(),id,"cv.pdf","cv.pdf",new byte[]{7})));
        var doc=new DocumentoCarpeta(id,"ANOTACION","ANOTACION.txt","prueba@example.test",false,new byte[]{1,2});
        when(docs.findByPostulacionIdOrderByFechaDesc(id)).thenReturn(List.of(doc));
        var datos=controller.listar(id);
        assertEquals("Persona ficticia - "+id,datos.get("nombre"));
        assertEquals(true,datos.get("cv"));
        assertEquals("cv.pdf",datos.get("cvNombre"));
        assertEquals(oferta,datos.get("ofertaId"));
        assertEquals(id,doc.postulacionId());
        assertEquals(doc.id(),((Map<?,?>)((List<?>)datos.get("documentos")).get(0)).get("id"));
        when(docs.findByIdAndPostulacionId(doc.id(),id)).thenReturn(Optional.of(doc));
        assertArrayEquals(doc.contenido(),controller.descargar(id,doc.id()).getBody());
        assertTrue(controller.descargar(id,doc.id()).getHeaders().getCacheControl().contains("no-store"));
        assertEquals(404,assertThrows(ResponseStatusException.class,()->controller.descargar(id,UUID.randomUUID())).getStatusCode().value());
    }
    @Test void evaluadorSoloConsultaCarpetaAsignada(){
        assertEquals(403,assertThrows(ResponseStatusException.class,()->controller.listar(id)).getStatusCode().value());
        autenticar("ANALISTA_RECLUTAMIENTO");
        assertEquals(403,assertThrows(ResponseStatusException.class,()->controller.listar(id)).getStatusCode().value());
        autenticar("EVALUADOR");
        when(usuarios.findByCorreoIgnoreCase("prueba@example.test")).thenReturn(Optional.of(new Usuario(evaluador,"Eval","prueba@example.test","hash",Rol.EVALUADOR,true)));
        assertEquals(403,assertThrows(ResponseStatusException.class,()->controller.listar(id)).getStatusCode().value());
        when(solicitudes.existsByPostulacionIdAndEvaluadorId(id,evaluador)).thenReturn(true);
        assertEquals("Postulante - "+id,controller.listar(id).get("nombre"));
        assertEquals(false,controller.listar(id).get("cv"));
        when(posts.findById(id)).thenReturn(Optional.empty());
        assertEquals(404,assertThrows(ResponseStatusException.class,()->controller.listar(id)).getStatusCode().value());
    }
    @Test void validaConsentimientoTextoYFormato() throws Exception {
        autenticar("ADMIN");
        for(String tipo:List.of("OTRO","ANOTACION","TRANSCRIPCION","INFORME")){
            assertEquals(400,assertThrows(ResponseStatusException.class,()->controller.guardar(id,tipo,null,"",false,()->"actor")).getStatusCode().value());
        }
        assertEquals(400,assertThrows(ResponseStatusException.class,()->controller.guardar(id,"TRANSCRIPCION",null,"Texto de prueba",false,()->"actor")).getStatusCode().value());
        assertEquals(400,assertThrows(ResponseStatusException.class,()->controller.guardar(id,"INFORME",new MockMultipartFile("file","cv.pdf","application/pdf",new byte[]{1,2}),"",false,()->"actor")).getStatusCode().value());
        verify(docs,never()).save(any());
        assertEquals("ANOTACION",controller.guardar(id,"ANOTACION",null,"Nota de prueba",false,()->"actor").get("tipo"));
        assertEquals(true,controller.guardar(id,"TRANSCRIPCION",null,"Transcripción ficticia",true,()->"actor").get("consentimiento"));
        var salida=new ByteArrayOutputStream();
        try(var pdf=new PDDocument()){pdf.addPage(new PDPage());pdf.save(salida);}
        assertEquals("Informe.pdf",controller.guardar(id,"INFORME",new MockMultipartFile("file","informe.pdf","application/pdf",salida.toByteArray()),"",false,()->"actor").get("nombre"));
        verify(docs,times(3)).save(any());
        verify(docs).save(argThat(d->d.tipo().equals("ANOTACION") && Arrays.equals(d.contenido(),"Nota de prueba".getBytes(StandardCharsets.UTF_8))));
    }
}
