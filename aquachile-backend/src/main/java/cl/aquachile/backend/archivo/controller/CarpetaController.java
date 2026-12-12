package cl.aquachile.backend.archivo.controller;
import cl.aquachile.backend.archivo.entity.DocumentoCarpeta;
import cl.aquachile.backend.archivo.repository.*;
import cl.aquachile.backend.postulacion.repository.PostulacionRepository;
import cl.aquachile.backend.postulante.repository.PostulanteRepository;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.*;
import java.util.*;
import java.security.Principal;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.apache.pdfbox.Loader;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
@RestController @RequestMapping("/api/postulaciones/{id}/carpeta") @SecurityRequirement(name="bearerAuth")
public class CarpetaController {
 private final DocumentoCarpetaRepository docs; private final PostulacionRepository posts; private final PostulanteRepository personas; private final CvAdjuntoRepository cvs;
 public CarpetaController(DocumentoCarpetaRepository d,PostulacionRepository p,PostulanteRepository pe,CvAdjuntoRepository c){docs=d;posts=p;personas=pe;cvs=c;}
 private cl.aquachile.backend.postulacion.entity.Postulacion post(UUID id){return posts.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Postulacion no encontrada"));}
 private Map<String,Object> metadata(DocumentoCarpeta d){return Map.of("id",d.id(),"tipo",d.tipo(),"nombre",d.nombre(),"autor",d.autor(),"fecha",d.fecha(),"consentimiento",d.consentimiento());}
 @GetMapping public Map<String,Object> listar(@PathVariable UUID id){var p=post(id);String nombre=personas.findById(p.postulanteId()).map(x->x.nombre()).orElse("Postulante");return Map.of("nombre",nombre+" - "+id,"postulacionId",id,"ofertaId",p.ofertaId(),"cv",cvs.findByPostulacionId(id).isPresent(),"documentos",docs.findByPostulacionIdOrderByFechaDesc(id).stream().map(this::metadata).toList());}
 @PostMapping(consumes=MediaType.MULTIPART_FORM_DATA_VALUE) @ResponseStatus(HttpStatus.CREATED)
 public Map<String,Object> guardar(@PathVariable UUID id,@RequestParam String tipo,@RequestParam(required=false) MultipartFile file,@RequestParam(defaultValue="") String texto,@RequestParam(defaultValue="false") boolean consentimiento,Principal principal) throws IOException {
  post(id); byte[] bytes; String nombre;
  if("INFORME".equals(tipo)) {if(file==null||file.isEmpty()||file.getSize()>5000000||!Objects.toString(file.getOriginalFilename(),"").toLowerCase(Locale.ROOT).endsWith(".pdf")) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Informe PDF maximo 5 MB"); bytes=file.getBytes();try(var pdf=Loader.loadPDF(bytes)){if(pdf.getNumberOfPages()==0)throw new IOException();}catch(IOException ex){throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"PDF invalido");} nombre="Informe.pdf";}
  else if(Set.of("ANOTACION","TRANSCRIPCION").contains(tipo)){if(texto.isBlank()||texto.length()>50000)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Texto obligatorio, maximo 50000 caracteres");if("TRANSCRIPCION".equals(tipo)&&!consentimiento)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Se requiere consentimiento");bytes=texto.getBytes(StandardCharsets.UTF_8);nombre=tipo+".txt";}
  else throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Tipo no permitido");
  return metadata(docs.save(new DocumentoCarpeta(id,tipo,nombre,principal.getName(),consentimiento,bytes)));
 }
 @GetMapping("/{documentoId}") public ResponseEntity<byte[]> descargar(@PathVariable UUID id,@PathVariable UUID documentoId){post(id);var d=docs.findByIdAndPostulacionId(documentoId,id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Documento no encontrado"));return ResponseEntity.ok().contentType(MediaType.APPLICATION_OCTET_STREAM).header(HttpHeaders.CONTENT_DISPOSITION,"attachment; filename="+d.nombre()).cacheControl(CacheControl.noStore()).body(d.contenido());}
}
