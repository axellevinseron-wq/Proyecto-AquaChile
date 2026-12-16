package cl.aquachile.backend.dashboard.service;

import cl.aquachile.backend.solicitud.repository.SolicitudRepository;
import cl.aquachile.backend.solicitud.entity.Solicitud;
import cl.aquachile.backend.entrevista.*;
import cl.aquachile.backend.usuario.repository.UsuarioRepository;
import cl.aquachile.backend.usuario.entity.*;
import cl.aquachile.backend.postulacion.repository.PostulacionRepository;
import cl.aquachile.backend.postulante.repository.PostulanteRepository;
import cl.aquachile.backend.oferta.repository.OfertaRepository;
import org.junit.jupiter.api.Test;
import java.time.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class JefaturaServiceTest {
    @Test void calculaCargaPlazosYReuniones(){
        var solicitudes=mock(SolicitudRepository.class);
        var entrevistas=mock(EntrevistaRepository.class);
        var usuarios=mock(UsuarioRepository.class);
        var posts=mock(PostulacionRepository.class);
        var personas=mock(PostulanteRepository.class);
        var ofertas=mock(OfertaRepository.class);
        var servicio=new JefaturaService(solicitudes,entrevistas,usuarios,posts,personas,ofertas);
        UUID ev=UUID.randomUUID(), sinCarga=UUID.randomUUID(), post=UUID.randomUUID();
        LocalDate hoy=LocalDate.of(2026,12,16);
        var a=new Solicitud(UUID.randomUUID(),post,ev,"EN_PROCESO","");a.fijarFechaLimite(hoy.minusDays(1));
        var b=new Solicitud(UUID.randomUUID(),post,null,"PENDIENTE","");
        var c=new Solicitud(UUID.randomUUID(),post,ev,"FINALIZADA","");c.fijarFechaLimite(hoy.minusDays(2));
        var d=new Solicitud(UUID.randomUUID(),post,ev,"PENDIENTE","");d.fijarFechaLimite(hoy);
        when(solicitudes.findAll()).thenReturn(List.of(a,b,c,d));
        when(usuarios.findAll()).thenReturn(List.of(new Usuario(ev,"Eva","eva@test.cl","",Rol.EVALUADOR,true),
                new Usuario(sinCarga,"José","jose@test.cl","",Rol.EVALUADOR,true)));
        when(posts.findAll()).thenReturn(List.of());when(personas.findAll()).thenReturn(List.of());when(ofertas.findAll()).thenReturn(List.of());
        var futura=new Entrevista();futura.solicitudId=a.id();futura.inicio="2026-12-17T10:00";
        var pasada=new Entrevista();pasada.solicitudId=b.id();pasada.inicio="2026-12-15T10:00";
        when(entrevistas.findAll()).thenReturn(List.of(futura,pasada));
        var r=servicio.calcular(hoy.atTime(12,0));
        assertEquals(4,r.total());assertEquals(2,r.pendientes());assertEquals(1,r.enProceso());assertEquals(1,r.finalizadas());
        assertEquals(1,r.vencidas());assertEquals(1,r.sinPlazo());assertEquals(1,r.sinAsignar());
        assertEquals(1,r.entrevistas().size());assertEquals(a.id(),r.entrevistas().getFirst().solicitudId());
        assertEquals("VENCE_HOY",r.solicitudes().stream().filter(x->x.id().equals(d.id())).findFirst().orElseThrow().plazo());
        assertEquals(1,r.carga().stream().filter(x->ev.equals(x.evaluadorId())).findFirst().orElseThrow().vencidas());
        assertEquals(0,r.carga().stream().filter(x->sinCarga.equals(x.evaluadorId())).findFirst().orElseThrow().pendientes());
    }
}
