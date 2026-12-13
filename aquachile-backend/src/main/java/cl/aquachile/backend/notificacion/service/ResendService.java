package cl.aquachile.backend.notificacion.service;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.client.RestClient;
import org.springframework.http.MediaType;
import org.slf4j.LoggerFactory;
import java.util.*;
import java.net.http.HttpClient;
import java.time.Duration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
@Service
public class ResendService {
 @Value("${RESEND_API_KEY:}") private String key;
 @Value("${RESEND_FROM:onboarding@resend.dev}") private String from;
 @Value("${RESEND_TEST_TO:}") private String testTo;
 @Value("${RESEND_ANALYST_TO:}") private String analyst;
 private final org.slf4j.Logger log=LoggerFactory.getLogger(getClass());
 public void enviar(String evento,String destinatario,String asunto,String mensaje,UUID referencia){
   Runnable envio=()->{
     if(key==null || key.isBlank() || testTo==null || testTo.isBlank()) {log.info("RESEND OMITIDO evento={} referencia={}",evento,referencia);return;}
     try {
       var factory=new JdkClientHttpRequestFactory(HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build());
       factory.setReadTimeout(Duration.ofSeconds(10));
       var respuesta=RestClient.builder().requestFactory(factory).baseUrl("https://api.resend.com").build().post().uri("/emails")
         .headers(h->h.setBearerAuth(key)).contentType(MediaType.APPLICATION_JSON)
         .body(Map.of("from",from,"to",List.of(testTo.trim()),"subject","[Demo AquaChile] "+asunto,"text",mensaje+"\n\nEquipo de Reclutamiento AquaChile\nDemostración académica."))
         .retrieve().body(Map.class);
       log.info("RESEND ACEPTADO evento={} referencia={} id={}",evento,referencia,respuesta==null?"sin-id":respuesta.get("id"));
     } catch(Exception ex){log.warn("RESEND ERROR evento={} referencia={} tipo={}",evento,referencia,ex.getClass().getSimpleName());}
   };
   if(TransactionSynchronizationManager.isSynchronizationActive() && TransactionSynchronizationManager.isActualTransactionActive()) {
      TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization(){public void afterCommit(){envio.run();}});
   } else envio.run();
 }
 public void postulacion(UUID id,String correo){
   enviar("POSTULACION",correo,"Postulación recibida","Hemos recibido tu postulación. Nuestro equipo revisará los antecedentes. Código: "+id,id);
   enviar("ANALISTA",analyst,"Nueva postulación","Existe una nueva postulación pendiente de revisión. Código: "+id,id);
 }
 public void estado(UUID id,String estado){
   String mensaje=switch(estado.toUpperCase(Locale.ROOT)){case "FINALIZADA","FINALIZADO","CERRADA","CERRADO" -> "El proceso de evaluación ha finalizado. Gracias por participar.";case "RECHAZADA","RECHAZADO" -> "En esta oportunidad no continuaremos con tu postulación. Agradecemos tu interés.";default -> "Tu proceso de selección ha sido actualizado. Consulta con el equipo de reclutamiento para más información.";};
   enviar("ESTADO",null,"Actualización de proceso: "+estado,mensaje+" Estado: "+estado+". Código: "+id,id);
 }
 public void asignacion(UUID id,String correo){enviar("ASIGNACION",correo,"Evaluación asignada","Se ha asignado una evaluación. Consulta el sistema interno. Código: "+id,id);}
}
