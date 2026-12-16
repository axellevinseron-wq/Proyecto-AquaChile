package cl.aquachile.backend.solicitud.service;

import cl.aquachile.backend.solicitud.entity.*;
import cl.aquachile.backend.solicitud.repository.SolicitudHistorialRepository;
import cl.aquachile.backend.usuario.repository.UsuarioRepository;
import cl.aquachile.backend.entrevista.*;
import org.junit.jupiter.api.*;
import org.mockito.ArgumentCaptor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import java.time.LocalDate;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SolicitudHistorialServiceTest {
    final SolicitudHistorialRepository repo=mock(SolicitudHistorialRepository.class);
    final EntrevistaRepository entrevistas=mock(EntrevistaRepository.class);
    final SolicitudHistorialService service=new SolicitudHistorialService(repo,mock(UsuarioRepository.class),entrevistas);
    final UUID id=UUID.randomUUID(),post=UUID.randomUUID(),eval=UUID.randomUUID();
    @BeforeEach void login(){SecurityContextHolder.getContext().setAuthentication(
        new UsernamePasswordAuthenticationToken("admin@test.cl","",List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))));}
    @AfterEach void logout(){SecurityContextHolder.clearContext();}
    @Test void registraActorFechaYEstado(){
        var a=new Solicitud(id,post,null,"PENDIENTE","");
        var b=new Solicitud(id,post,eval,"EN_PROCESO","nota");
        b.fijarFechaLimite(LocalDate.of(2027,1,1));
        service.cambios(id,SolicitudHistorialService.Snapshot.de(a),SolicitudHistorialService.Snapshot.de(b));
        var captor=ArgumentCaptor.forClass(SolicitudHistorial.class);
        verify(repo,times(4)).save(captor.capture());
        var cambios=captor.getAllValues();
        assertTrue(cambios.stream().allMatch(x->x.actor().equals("admin@test.cl") && x.fecha()!=null && x.solicitudId().equals(id)));
        assertEquals(Set.of("ESTADO","ASIGNACION","OBSERVACIONES","PLAZO"),new HashSet<>(cambios.stream().map(SolicitudHistorial::accion).toList()));
        assertTrue(cambios.stream().anyMatch(x->x.detalle().contains("PENDIENTE → EN_PROCESO")));
    }
    @Test void noDuplicaSinCambios(){
        var snapshot=SolicitudHistorialService.Snapshot.de(new Solicitud(id,post,eval,"PENDIENTE",""));
        service.cambios(id,snapshot,snapshot);
        verify(repo,never()).save(any());
    }
    @Test void registraEntrevistaConfirmada(){
        var e=new Entrevista();e.solicitudId=id;e.inicio="2027-01-01T10:00";e.fin="2027-01-01T10:30";
        service.guardarEntrevista(e,null,null,null);
        verify(entrevistas).save(e);
        verify(repo).save(argThat(x->x.accion().equals("ENTREVISTA_AGENDADA")));
    }
}
