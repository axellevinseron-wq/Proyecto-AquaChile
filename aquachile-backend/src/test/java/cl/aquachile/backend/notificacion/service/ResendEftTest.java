package cl.aquachile.backend.notificacion.service;

import org.junit.jupiter.api.Test;
import org.springframework.http.*;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.client.RestClient;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class ResendEftTest {
    @Test void sinConfiguracionNoRealizaLlamadasYConstruyeEventos(){
        var service=spy(new ResendService());
        var id=UUID.randomUUID();
        ReflectionTestUtils.setField(service,"analyst","analista@example.test");
        service.postulacion(id,"persona@example.test");
        service.estado(id,"FINALIZADA");service.estado(id,"RECHAZADA");service.estado(id,"PENDIENTE");
        service.asignacion(id,"eval@example.test");
        verify(service).enviar(eq("POSTULACION"),eq("persona@example.test"),eq("Postulación recibida"),contains(id.toString()),eq(id));
        verify(service).enviar(eq("ANALISTA"),eq("analista@example.test"),eq("Nueva postulación"),contains(id.toString()),eq(id));
        verify(service).enviar(eq("ESTADO"),isNull(),eq("Actualización de proceso: FINALIZADA"),contains("ha finalizado"),eq(id));
        verify(service).enviar(eq("ESTADO"),isNull(),eq("Actualización de proceso: RECHAZADA"),contains("no continuaremos"),eq(id));
        verify(service).enviar(eq("ESTADO"),isNull(),eq("Actualización de proceso: PENDIENTE"),contains("ha sido actualizado"),eq(id));
        verify(service).enviar(eq("ASIGNACION"),eq("eval@example.test"),eq("Evaluación asignada"),contains(id.toString()),eq(id));
    }
    @Test void enviaSoloDestinatarioDePruebaDespuesDelCommit(){
        var service=new ResendService();
        ReflectionTestUtils.setField(service,"key","token-ficticio");
        ReflectionTestUtils.setField(service,"from","origen@example.test");
        ReflectionTestUtils.setField(service,"testTo","destino@example.test");
        var realBuilder=RestClient.builder().baseUrl("https://api.resend.com");
        var server=MockRestServiceServer.bindTo(realBuilder).build();
        server.expect(requestTo("https://api.resend.com/emails"))
                .andExpect(method(HttpMethod.POST)).andExpect(header("Authorization","Bearer token-ficticio"))
                .andExpect(jsonPath("$.to[0]").value("destino@example.test"))
                .andExpect(jsonPath("$.to[1]").doesNotExist())
                .andExpect(jsonPath("$.subject").value("[Demo AquaChile] Asunto"))
                .andRespond(withSuccess("{\"id\":\"correo-falso\"}",MediaType.APPLICATION_JSON));
        var client=realBuilder.build();
        // No permite que requestFactory de producción sustituya el transporte simulado.
        var builder=mock(RestClient.Builder.class,RETURNS_SELF);
        when(builder.build()).thenReturn(client);
        try(var rest=mockStatic(RestClient.class)){
            rest.when(RestClient::builder).thenReturn(builder);
            TransactionSynchronizationManager.initSynchronization();
            TransactionSynchronizationManager.setActualTransactionActive(true);
            try{
                service.enviar("PRUEBA","no-enviar@example.test","Asunto","Mensaje",UUID.randomUUID());
                rest.verify(RestClient::builder,never());
                var sincronizaciones=TransactionSynchronizationManager.getSynchronizations();
                assertEquals(1,sincronizaciones.size());
                sincronizaciones.get(0).afterCommit();
                rest.verify(RestClient::builder);
                server.verify();
            }finally{
                TransactionSynchronizationManager.clearSynchronization();
                TransactionSynchronizationManager.setActualTransactionActive(false);
            }
        }
    }
    @Test void errorHttpNoInterrumpeElProceso(){
        var service=new ResendService();
        ReflectionTestUtils.setField(service,"key","token-ficticio");
        ReflectionTestUtils.setField(service,"from","origen@example.test");
        ReflectionTestUtils.setField(service,"testTo","destino@example.test");
        var real=RestClient.builder().baseUrl("https://api.resend.com");
        var server=MockRestServiceServer.bindTo(real).build();
        server.expect(requestTo("https://api.resend.com/emails")).andRespond(withStatus(HttpStatus.BAD_REQUEST));
        var client=real.build();
        var builder=mock(RestClient.Builder.class,RETURNS_SELF);
        when(builder.build()).thenReturn(client);
        try(var rest=mockStatic(RestClient.class)){
            rest.when(RestClient::builder).thenReturn(builder);
            assertDoesNotThrow(()->service.enviar("PRUEBA","no-enviar@example.test","Asunto","Mensaje",UUID.randomUUID()));
            server.verify();
        }
    }
}
