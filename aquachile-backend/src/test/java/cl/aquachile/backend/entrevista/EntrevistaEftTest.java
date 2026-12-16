package cl.aquachile.backend.entrevista;

import cl.aquachile.backend.common.security.AccesoEvaluador;
import cl.aquachile.backend.solicitud.repository.SolicitudRepository;
import cl.aquachile.backend.solicitud.service.SolicitudHistorialService;
import org.junit.jupiter.api.*;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;
import java.time.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class EntrevistaEftTest {
    final UUID id=UUID.randomUUID();
    final EntrevistaRepository repo=mock(EntrevistaRepository.class);
    final SolicitudRepository solicitudes=mock(SolicitudRepository.class);
    final AccesoEvaluador acceso=mock(AccesoEvaluador.class);
    final SolicitudHistorialService historial=mock(SolicitudHistorialService.class);
    final EntrevistaController controller=new EntrevistaController(repo,solicitudes);
    final String hora=LocalDateTime.now(ZoneId.of("America/Santiago")).plusDays(2).withSecond(0).withNano(0).toString();
    @BeforeEach void preparar(){
        ReflectionTestUtils.setField(controller,"acceso",acceso);
        ReflectionTestUtils.setField(controller,"historial",historial);
        controller.clientId="cliente-ficticio";controller.secret="secreto-ficticio";controller.refresh="token-ficticio";
        controller.permitidos="prueba@gmail.com";
        when(solicitudes.existsById(id)).thenReturn(true);
        when(repo.save(any(Entrevista.class))).thenAnswer(inv->inv.getArgument(0));
    }
    @AfterEach void limpiar(){SecurityContextHolder.clearContext();}
    @Test void consultaYControlaPermisos(){
        assertNull(controller.consultar(id).eventoId);
        var entrevista=new Entrevista();entrevista.solicitudId=id;entrevista.eventoId="evento";
        when(repo.findById(id)).thenReturn(Optional.of(entrevista));
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken("eval@example.test","",List.of(new SimpleGrantedAuthority("ROLE_EVALUADOR"))));
        assertSame(entrevista,controller.consultar(id));
        verify(acceso).solicitud(id);
        doThrow(AccesoEvaluador.prohibido()).when(acceso).solicitud(id);
        assertEquals(403,assertThrows(ResponseStatusException.class,()->controller.consultar(id)).getStatusCode().value());
        SecurityContextHolder.clearContext();
        assertEquals(404,assertThrows(ResponseStatusException.class,()->controller.consultar(UUID.randomUUID())).getStatusCode().value());
    }
    @Test void rechazaConfiguracionFechaDuracionEInvitadosSinLlamarGoogle(){
        var peticion=new EntrevistaController.Peticion(hora,30,"prueba@gmail.com");
        controller.secret="";
        assertEquals(503,assertThrows(ResponseStatusException.class,()->controller.guardar(id,peticion)).getStatusCode().value());
        controller.secret="secreto-ficticio";
        for(var mala:List.of(
                new EntrevistaController.Peticion("fecha-no-valida",30,"prueba@gmail.com"),
                new EntrevistaController.Peticion("2000-01-01T10:00",30,"prueba@gmail.com"),
                new EntrevistaController.Peticion(hora,5,"prueba@gmail.com"),
                new EntrevistaController.Peticion(hora,130,"prueba@gmail.com"),
                new EntrevistaController.Peticion(hora,30,""),
                new EntrevistaController.Peticion(hora,30,"no-permitido@example.test"))){
            assertEquals(400,assertThrows(ResponseStatusException.class,()->controller.guardar(id,mala)).getStatusCode().value());
        }
        verify(repo,never()).save(any());
        verifyNoInteractions(historial);
    }
    @Test void agendaEventoConRespuestaHttpSimulada(){
        String urlToken="https://oauth2.googleapis.com/token";
        String urlEventos="https://www.googleapis.com/calendar/v3/calendars/primary/events";
        String eventoId="ac"+id.toString().replace("-","");
        // Crear los clientes simulados antes de sustituir las factorias estaticas.
        var tokenBuilder=RestClient.builder();
        var tokenServer=MockRestServiceServer.bindTo(tokenBuilder).build();
        tokenServer.expect(requestTo(urlToken)).andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess("{\"access_token\":\"token-ficticio\"}",MediaType.APPLICATION_JSON));
        var tokenClient=tokenBuilder.build();
        var apiBuilder=RestClient.builder();
        var apiServer=MockRestServiceServer.bindTo(apiBuilder).build();
        apiServer.expect(requestTo(urlEventos+"/"+eventoId)).andExpect(method(HttpMethod.GET))
                .andRespond(withStatus(HttpStatus.NOT_FOUND));
        apiServer.expect(requestTo(urlEventos+"?conferenceDataVersion=1&sendUpdates=all")).andExpect(method(HttpMethod.POST))
                .andExpect(jsonPath("$.id").value(eventoId)).andExpect(jsonPath("$.visibility").value("private"))
                .andRespond(withSuccess("{\"htmlLink\":\"https://example.test/evento\",\"hangoutLink\":\"https://example.test/meet\"}",MediaType.APPLICATION_JSON));
        var apiClient=apiBuilder.build();
        var factory=mock(RestClient.Builder.class,RETURNS_SELF);
        when(factory.build()).thenReturn(apiClient);
        try(var rest=mockStatic(RestClient.class)){
            rest.when(RestClient::create).thenReturn(tokenClient);
            rest.when(RestClient::builder).thenReturn(factory);
            var resultado=controller.guardar(id,new EntrevistaController.Peticion(hora,30,"prueba@gmail.com"));
            assertEquals(eventoId,resultado.eventoId);
            assertEquals("AGENDADA",resultado.estado);
            assertEquals("https://example.test/meet",resultado.meet);
            assertEquals("prueba@gmail.com",resultado.participantes);
            verify(historial).guardarEntrevista(resultado,null,null,null);
            verify(repo).save(resultado);
            tokenServer.verify();apiServer.verify();
        }
    }
    @Test void falloDeTokenNoAgendaNiRegistra(){
        var builder=RestClient.builder();
        var server=MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo("https://oauth2.googleapis.com/token")).andRespond(withStatus(HttpStatus.UNAUTHORIZED));
        var token=builder.build();
        try(var rest=mockStatic(RestClient.class)){
            rest.when(RestClient::create).thenReturn(token);
            assertEquals(502,assertThrows(ResponseStatusException.class,()->controller.guardar(id,new EntrevistaController.Peticion(hora,30,"prueba@gmail.com"))).getStatusCode().value());
            verify(repo,never()).save(any());
            verifyNoInteractions(historial);
            server.verify();
        }
    }
}
