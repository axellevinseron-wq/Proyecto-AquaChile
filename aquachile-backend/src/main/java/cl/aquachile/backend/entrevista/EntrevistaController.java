package cl.aquachile.backend.entrevista;

import cl.aquachile.backend.common.security.AccesoEvaluador;
import cl.aquachile.backend.solicitud.repository.SolicitudRepository;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.http.MediaType;
import org.springframework.util.LinkedMultiValueMap;
import java.time.*;
import java.util.*;
@io.swagger.v3.oas.annotations.security.SecurityRequirement(name="bearerAuth")
@RestController
@RequestMapping("/api/solicitudes/{id}/entrevista")
public class EntrevistaController {
 @org.springframework.beans.factory.annotation.Autowired private AccesoEvaluador acceso;
 @org.springframework.beans.factory.annotation.Autowired private cl.aquachile.backend.solicitud.service.SolicitudHistorialService historial;
 private final EntrevistaRepository repo;
 private final SolicitudRepository solicitudes;
 @Value("${GOOGLE_CLIENT_ID:}") String clientId;
 @Value("${GOOGLE_CLIENT_SECRET:}") String secret;
 @Value("${GOOGLE_REFRESH_TOKEN:}") String refresh;
 @Value("${GOOGLE_TEST_INVITEES:}") String permitidos;
 public EntrevistaController(EntrevistaRepository repo,SolicitudRepository solicitudes){this.repo=repo;this.solicitudes=solicitudes;}
 record Peticion(String inicio,int minutos,String participantes){}
 private void existe(UUID id){if(AccesoEvaluador.esEvaluador()) acceso.solicitud(id); if(!solicitudes.existsById(id)) throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Solicitud inexistente");}
 @GetMapping public Entrevista consultar(@PathVariable UUID id){existe(id);return repo.findById(id).orElseGet(Entrevista::new);}
 @PutMapping public synchronized Entrevista guardar(@PathVariable UUID id,@RequestBody Peticion p){
  existe(id);
  if(clientId.isBlank()||secret.isBlank()||refresh.isBlank()) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Configura OAuth de Google");
  ZonedDateTime inicio;
  try {inicio=LocalDateTime.parse(p.inicio()).atZone(ZoneId.of("America/Santiago"));}catch(Exception e){throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Fecha invalida");}
  if(inicio.toInstant().isBefore(Instant.now())||p.minutos()<15||p.minutos()>120) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Fecha futura y duracion de 15 a 120 minutos requeridas");
  var allowed=Arrays.stream(permitidos.toLowerCase(Locale.ROOT).split(",")).map(String::trim).toList();
  var invitados=Arrays.stream(Objects.toString(p.participantes(),"").toLowerCase(Locale.ROOT).split(",")).map(String::trim).filter(x->!x.isEmpty()).distinct().toList();
  if(invitados.isEmpty()||invitados.size()>5||invitados.stream().anyMatch(x->!allowed.contains(x)||!x.matches("[a-z0-9.!#$%&'*+/=?^_`{|}~-]+@(?:gmail\\.com|outlook\\.com|outlook\\.cl|hotmail\\.com|hotmail\\.cl|live\\.com|duocuc\\.cl|duoc\\.cl)"))) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Usa solo correos de prueba autorizados");
  var fin=inicio.plusMinutes(p.minutos());
  var e=repo.findById(id).orElseGet(Entrevista::new);
  String antesInicio=e.inicio, antesFin=e.fin, antesInvitados=e.participantes;
  e.solicitudId=id;
  String eventId="ac"+id.toString().replace("-", "");
  try {
   var form=new LinkedMultiValueMap<String,String>();form.add("client_id",clientId);form.add("client_secret",secret);form.add("refresh_token",refresh);form.add("grant_type","refresh_token");
   var token=RestClient.create().post().uri("https://oauth2.googleapis.com/token").contentType(MediaType.APPLICATION_FORM_URLENCODED).body(form).retrieve().body(Map.class);
   var api=RestClient.builder().requestFactory(new org.springframework.http.client.JdkClientHttpRequestFactory()).defaultHeader("Authorization","Bearer "+token.get("access_token")).build();
   var body=new HashMap<String,Object>();body.put("summary","AquaChile EFT - Entrevista de evaluacion");body.put("visibility","private");body.put("start",Map.of("dateTime",inicio.format(java.time.format.DateTimeFormatter.ofPattern("uuuu-MM-dd'T'HH:mm:ssXXX")),"timeZone","America/Santiago"));body.put("end",Map.of("dateTime",fin.format(java.time.format.DateTimeFormatter.ofPattern("uuuu-MM-dd'T'HH:mm:ssXXX")),"timeZone","America/Santiago"));body.put("attendees",invitados.stream().map(x->Map.of("email",x)).toList());
   Map evento;
   try {evento=api.get().uri("https://www.googleapis.com/calendar/v3/calendars/primary/events/{id}",eventId).retrieve().body(Map.class);}catch(RestClientResponseException ex){if(ex.getStatusCode().value()!=404)throw ex;evento=null;}
   if(evento==null||evento.get("hangoutLink")==null)body.put("conferenceData",Map.of("createRequest",Map.of("requestId",UUID.randomUUID().toString(),"conferenceSolutionKey",Map.of("type","hangoutsMeet"))));
   if(evento==null){body.put("id",eventId);evento=api.post().uri("https://www.googleapis.com/calendar/v3/calendars/primary/events?conferenceDataVersion=1&sendUpdates=all").contentType(MediaType.APPLICATION_JSON).body(body).retrieve().body(Map.class);}else{evento=api.patch().uri("https://www.googleapis.com/calendar/v3/calendars/primary/events/{id}?conferenceDataVersion=1&sendUpdates=all",eventId).contentType(MediaType.APPLICATION_JSON).body(body).retrieve().body(Map.class);}
   e.eventoId=eventId;e.inicio=inicio.toLocalDateTime().toString();e.fin=fin.toLocalDateTime().toString();e.participantes=String.join(",",invitados);e.calendario=Objects.toString(evento.get("htmlLink"),"");e.meet=Objects.toString(evento.get("hangoutLink"),"");e.estado=e.meet.isBlank()?"MEET_PENDIENTE":"AGENDADA";historial.guardarEntrevista(e,antesInicio,antesFin,antesInvitados);
   for(int i=0;i<10&&e.meet.isBlank();i++){Thread.sleep(1500);evento=api.get().uri("https://www.googleapis.com/calendar/v3/calendars/primary/events/{id}",eventId).retrieve().body(Map.class);e.meet=Objects.toString(evento.get("hangoutLink"),"");}
   e.estado=e.meet.isBlank()?"MEET_PENDIENTE":"AGENDADA";return repo.save(e);
  }catch(InterruptedException ex){Thread.currentThread().interrupt();throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Consulta nuevamente la entrevista");}catch(Exception ex){System.err.println("CALENDAR ERROR tipo="+ex.getClass().getSimpleName()+(ex instanceof RestClientResponseException http ? " HTTP="+http.getStatusCode().value() : ""));if(ex instanceof RestClientResponseException http){var matcher=java.util.regex.Pattern.compile("\\\"reason\\\"\\s*:\\s*\\\"([a-zA-Z0-9_]+)\\\"").matcher(http.getResponseBodyAsString());while(matcher.find())System.err.println("CALENDAR GOOGLE reason="+matcher.group(1));} throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,"Google Calendar no confirmo la operacion. Revisa OAuth y vuelve a consultar o reintentar.");}
 }
}
