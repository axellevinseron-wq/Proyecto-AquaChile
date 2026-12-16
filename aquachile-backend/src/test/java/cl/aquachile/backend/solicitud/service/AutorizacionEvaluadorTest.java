package cl.aquachile.backend.solicitud.service;

import cl.aquachile.backend.common.security.AccesoEvaluador;
import cl.aquachile.backend.solicitud.entity.Solicitud;
import cl.aquachile.backend.solicitud.dto.SolicitudRequest;
import cl.aquachile.backend.solicitud.repository.SolicitudRepository;
import cl.aquachile.backend.postulacion.repository.PostulacionRepository;
import cl.aquachile.backend.usuario.repository.UsuarioRepository;
import cl.aquachile.backend.usuario.entity.*;
import org.junit.jupiter.api.*;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AutorizacionEvaluadorTest {
    final SolicitudRepository repo=mock(SolicitudRepository.class);
    final PostulacionRepository posts=mock(PostulacionRepository.class);
    final UsuarioRepository usuarios=mock(UsuarioRepository.class);
    final SolicitudService service=new SolicitudService(repo,posts,usuarios);
    final AccesoEvaluador acceso=new AccesoEvaluador(usuarios,repo,posts);
    final UUID yo=UUID.randomUUID(), otro=UUID.randomUUID(), id=UUID.randomUUID(), post=UUID.randomUUID();
    final Solicitud propia=new Solicitud(id,post,yo,"PENDIENTE","");
    @BeforeEach void login(){
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
            "eval@test.cl","",List.of(new SimpleGrantedAuthority("ROLE_EVALUADOR"))));
        when(usuarios.findByCorreoIgnoreCase("eval@test.cl")).thenReturn(Optional.of(new Usuario(yo,"Eval","eval@test.cl","",Rol.EVALUADOR,true)));
        ReflectionTestUtils.setField(service,"acceso",acceso);
        ReflectionTestUtils.setField(service,"historial",mock(SolicitudHistorialService.class));
    }
    @AfterEach void logout(){SecurityContextHolder.clearContext();}
    @Test void listaSoloAsignadas(){
        when(repo.findByEvaluadorId(yo)).thenReturn(List.of(propia));
        assertEquals(List.of(propia),service.listar());
        verify(repo,never()).listar();
    }
    @Test void deniegaSolicitudAjena(){
        when(repo.obtener(id)).thenReturn(Optional.of(new Solicitud(id,post,otro,"PENDIENTE","")));
        assertEquals(403,assertThrows(ResponseStatusException.class,()->service.obtener(id)).getStatusCode().value());
    }
    @Test void noPuedeReasignar(){
        when(repo.bloquear(id)).thenReturn(Optional.of(propia));
        var r=new SolicitudRequest(post,otro,"PENDIENTE","",null,null);
        assertEquals(403,assertThrows(ResponseStatusException.class,()->service.actualizar(id,r)).getStatusCode().value());
        verify(repo,never()).guardar(any());
    }
    @Test void noPuedeCambiarPostulacion(){
        when(repo.bloquear(id)).thenReturn(Optional.of(propia));
        var r=new SolicitudRequest(UUID.randomUUID(),yo,"PENDIENTE","",null,null);
        assertEquals(403,assertThrows(ResponseStatusException.class,()->service.actualizar(id,r)).getStatusCode().value());
    }
    @Test void permiteActualizarPropia(){
        when(repo.bloquear(id)).thenReturn(Optional.of(propia));
        when(posts.existsById(post)).thenReturn(true);
        when(usuarios.findById(yo)).thenReturn(Optional.of(new Usuario(yo,"Eval","eval@test.cl","",Rol.EVALUADOR,true)));
        when(repo.guardar(any())).thenAnswer(i->i.getArgument(0));
        assertEquals("EN_PROCESO",service.actualizar(id,new SolicitudRequest(post,yo,"EN_PROCESO","nota",null,null)).estado());
    }
    @Test void noPuedeCrearNiEliminar(){
        assertEquals(403,assertThrows(ResponseStatusException.class,()->service.crear(new SolicitudRequest(post,yo,"PENDIENTE","",null,null))).getStatusCode().value());
        assertEquals(403,assertThrows(ResponseStatusException.class,()->service.eliminar(id)).getStatusCode().value());
    }
    @Test void deniegaCvAjeno(){
        assertEquals(403,assertThrows(ResponseStatusException.class,()->acceso.postulacion(post)).getStatusCode().value());
    }
}
