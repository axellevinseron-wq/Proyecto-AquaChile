package cl.aquachile.backend.solicitud.service;

import cl.aquachile.backend.common.security.AccesoEvaluador;
import cl.aquachile.backend.entrevista.*;
import cl.aquachile.backend.postulacion.repository.PostulacionRepository;
import cl.aquachile.backend.solicitud.entity.*;
import cl.aquachile.backend.solicitud.repository.*;
import cl.aquachile.backend.usuario.repository.UsuarioRepository;
import cl.aquachile.backend.usuario.entity.*;
import org.junit.jupiter.api.*;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;
import java.time.LocalDate;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SeguimientoPlazosEftTest {
    @AfterEach void limpiar(){SecurityContextHolder.clearContext();}
    @Test void adminDefinePlazoYEvaluadorNoPuedeCambiarlo(){
        var repo=mock(SolicitudRepository.class);
        var historial=mock(SolicitudHistorialService.class);
        var usuarios=mock(UsuarioRepository.class);
        var service=new SolicitudService(repo,mock(PostulacionRepository.class),usuarios);
        ReflectionTestUtils.setField(service,"historial",historial);
        var id=UUID.randomUUID();
        var fecha=LocalDate.of(2026,12,16);
        var s=new Solicitud(id,UUID.randomUUID(),null,"PENDIENTE","",fecha,null);
        when(repo.bloquear(id)).thenReturn(Optional.of(s));
        when(repo.guardar(any())).thenAnswer(i->i.getArgument(0));
        assertEquals(400,assertThrows(ResponseStatusException.class,()->service.fijarPlazo(id,fecha.minusDays(1))).getStatusCode().value());
        assertEquals(fecha.plusDays(3),service.fijarPlazo(id,fecha.plusDays(3)).fechaLimite());
        verify(historial).cambios(eq(id),argThat(a->a.fechaLimite()==null),argThat(n->fecha.plusDays(3).equals(n.fechaLimite())));
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken("eval@example.test","",List.of(new SimpleGrantedAuthority("ROLE_EVALUADOR"))));
        assertEquals(403,assertThrows(ResponseStatusException.class,()->service.fijarPlazo(id,null)).getStatusCode().value());
        assertEquals(403,assertThrows(ResponseStatusException.class,service::historialReciente).getStatusCode().value());
        verify(repo,times(1)).guardar(any());
    }
    @Test void rastreaFechasPostulacionYReprogramacion(){
        var repo=mock(SolicitudHistorialRepository.class);
        var usuarios=mock(UsuarioRepository.class);
        var entrevistas=mock(EntrevistaRepository.class);
        var historial=new SolicitudHistorialService(repo,usuarios,entrevistas);
        var id=UUID.randomUUID();var responsable=UUID.randomUUID();
        when(usuarios.findById(responsable)).thenReturn(Optional.of(new Usuario(responsable,"Evaluador","eval@example.test","hash",Rol.EVALUADOR,true)));
        var fecha=LocalDate.of(2026,12,16);
        var previa=new Solicitud(id,UUID.randomUUID(),responsable,"PENDIENTE","",fecha,null);
        var nueva=new Solicitud(id,UUID.randomUUID(),responsable,"PENDIENTE","",fecha.plusDays(1),fecha.plusDays(3));
        historial.creado(previa);
        historial.cambios(id,SolicitudHistorialService.Snapshot.de(previa),SolicitudHistorialService.Snapshot.de(nueva));
        var e=new Entrevista();e.solicitudId=id;e.inicio="2026-12-20T10:00";e.fin="2026-12-20T10:30";e.participantes="prueba@example.test";
        historial.guardarEntrevista(e,"2026-12-19T10:00","2026-12-19T10:30","prueba@example.test");
        verify(repo).save(argThat(x->x.accion().equals("CREACION") && x.actor().equals("SISTEMA")));
        for(String accion:List.of("POSTULACION","FECHA_SOLICITUD","FECHA_EVALUACION","ENTREVISTA_REPROGRAMADA")){
            verify(repo).save(argThat(x->x.accion().equals(accion)&&x.solicitudId().equals(id)));
        }
        historial.porSolicitud(id);historial.recientes();
        verify(repo).findBySolicitudIdOrderByFechaDesc(id);
        verify(repo).findAllByOrderByFechaDesc(org.springframework.data.domain.PageRequest.of(0,100));
    }
}
