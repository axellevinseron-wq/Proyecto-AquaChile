package cl.aquachile.backend.postulacion.controller;

import cl.aquachile.backend.common.security.AccesoEvaluador;

import cl.aquachile.backend.postulacion.entity.Postulacion;import cl.aquachile.backend.postulacion.service.PostulacionService;import cl.aquachile.backend.postulacion.dto.PostulacionRequest;import jakarta.validation.Valid;import org.springframework.web.bind.annotation.*;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;import org.springframework.http.*;import java.util.*;
@SecurityRequirement(name="bearerAuth")
@RestController @RequestMapping("/api/postulaciones") public class PostulacionController {
 @org.springframework.beans.factory.annotation.Autowired private AccesoEvaluador acceso;
 private final PostulacionService service; public PostulacionController(PostulacionService service){this.service=service;}
 @GetMapping public List<Postulacion> listar(){var lista=service.listar(); if(!AccesoEvaluador.esEvaluador()) return lista; var ids=acceso.postulacionesPropias(); return lista.stream().filter(x->ids.contains(x.id())).toList();}
 @GetMapping("/{id}") public Postulacion obtener(@PathVariable UUID id){if(AccesoEvaluador.esEvaluador()) acceso.postulacion(id); return service.obtener(id);}
 @PostMapping public ResponseEntity<Postulacion> crear(@Valid @RequestBody PostulacionRequest r){return ResponseEntity.status(HttpStatus.CREATED).body(service.crear(r));}
 @PutMapping("/{id}") public Postulacion actualizar(@PathVariable UUID id,@Valid @RequestBody PostulacionRequest r){return service.actualizar(id,r);}
 @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void eliminar(@PathVariable UUID id){service.eliminar(id);}
}
