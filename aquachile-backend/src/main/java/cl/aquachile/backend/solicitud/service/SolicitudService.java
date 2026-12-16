package cl.aquachile.backend.solicitud.service;

import cl.aquachile.backend.common.security.AccesoEvaluador;

import cl.aquachile.backend.solicitud.repository.SolicitudRepository;import cl.aquachile.backend.solicitud.entity.Solicitud;import cl.aquachile.backend.solicitud.dto.SolicitudRequest;import org.springframework.stereotype.Service;import org.springframework.web.server.ResponseStatusException;import org.springframework.http.HttpStatus;import java.util.*;import cl.aquachile.backend.postulacion.repository.PostulacionRepository;import cl.aquachile.backend.usuario.repository.UsuarioRepository;import cl.aquachile.backend.usuario.entity.Rol;
@Service public class SolicitudService {
 @org.springframework.beans.factory.annotation.Autowired(required=false)
 private cl.aquachile.backend.notificacion.service.ResendService resend;

 @org.springframework.beans.factory.annotation.Autowired private AccesoEvaluador acceso;
 @org.springframework.beans.factory.annotation.Autowired private SolicitudHistorialService historial;
 private final SolicitudRepository repo;private final PostulacionRepository postulaciones;private final UsuarioRepository usuarios;public SolicitudService(SolicitudRepository repo,PostulacionRepository postulaciones,UsuarioRepository usuarios){this.repo=repo;this.postulaciones=postulaciones;this.usuarios=usuarios;}
 public List<Solicitud> listar(){return AccesoEvaluador.esEvaluador() ? acceso.solicitudesPropias() : repo.listar();}
 public Solicitud obtener(UUID id){var s=repo.obtener(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Solicitud no encontrado")); if(AccesoEvaluador.esEvaluador()) acceso.solicitud(s); return s;}
 private void validar(SolicitudRequest r){if(!postulaciones.existsById(r.postulacionId()))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Postulacion inexistente");if(r.evaluadorId()!=null){var evaluador=usuarios.findById(r.evaluadorId()).orElseThrow(()->new ResponseStatusException(HttpStatus.BAD_REQUEST,"Evaluador inexistente"));if(!evaluador.activo() || (evaluador.rol()!=Rol.EVALUADOR && evaluador.rol()!=Rol.ADMIN))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"El responsable debe ser evaluador o administrador");}}
 @org.springframework.transaction.annotation.Transactional
 public Solicitud crear(SolicitudRequest r){if(AccesoEvaluador.esEvaluador()) throw AccesoEvaluador.prohibido(); validar(r);var guardada=repo.guardar(new Solicitud(UUID.randomUUID(),r.postulacionId(), r.evaluadorId(), r.estado(), r.observaciones(), r.fechaSolicitud()!=null?r.fechaSolicitud():java.time.LocalDate.now(), r.fechaEvaluacion()));historial.creado(guardada);if(resend!=null) resend.enviar("SOLICITUD_EVALUACION",null,"Nueva solicitud de evaluación","Nueva solicitud registrada. Código: "+guardada.id(),guardada.id());if(resend!=null && guardada.evaluadorId()!=null) resend.asignacion(guardada.id(), usuarios.findById(guardada.evaluadorId()).map(u->u.correo()).orElse(""));return guardada;}
 private Solicitud bloquear(UUID id) {
  var s=repo.bloquear(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Solicitud no encontrada"));
  if(AccesoEvaluador.esEvaluador()) acceso.solicitud(s);
  return s;
 }
 @org.springframework.transaction.annotation.Transactional
 public Solicitud actualizar(UUID id,SolicitudRequest r){var anterior=bloquear(id); var snapshot=SolicitudHistorialService.Snapshot.de(anterior); String estadoAnterior=anterior.estado(); String observacionesAnteriores=anterior.observaciones(); UUID evaluadorAnterior=anterior.evaluadorId();
 if(AccesoEvaluador.esEvaluador()){
   if(!Objects.equals(anterior.postulacionId(),r.postulacionId()) || !Objects.equals(evaluadorAnterior,r.evaluadorId())) throw AccesoEvaluador.prohibido();
   var fecha = Objects.equals(anterior.estado(),r.estado()) ? anterior.fechaEvaluacion() :
       ("FINALIZADA".equals(r.estado()) ? java.time.LocalDate.now(java.time.ZoneId.of("America/Santiago")) : null);
   r=new SolicitudRequest(anterior.postulacionId(),evaluadorAnterior,r.estado(),r.observaciones(),anterior.fechaSolicitud(),fecha);
 }
 validar(r);var nueva=new Solicitud(id,r.postulacionId(), r.evaluadorId(), r.estado(), r.observaciones(), AccesoEvaluador.esEvaluador()?anterior.fechaSolicitud():(r.fechaSolicitud()!=null?r.fechaSolicitud():java.time.LocalDate.now()), r.fechaEvaluacion()); nueva.fijarFechaLimite(snapshot.fechaLimite()); var guardada=repo.guardar(nueva); historial.cambios(id,snapshot,SolicitudHistorialService.Snapshot.de(guardada)); if(resend!=null){if(guardada.evaluadorId()!=null && !Objects.equals(evaluadorAnterior,guardada.evaluadorId())) resend.asignacion(id,usuarios.findById(guardada.evaluadorId()).map(u->u.correo()).orElse(""));if(!Objects.equals(observacionesAnteriores,guardada.observaciones())) resend.enviar("OBSERVACIONES",null,"Observaciones actualizadas","Se actualizaron las observaciones internas. Consulta el sistema. Código: "+id,id);if(!Objects.equals(estadoAnterior,guardada.estado())) resend.enviar("ESTADO",null,"Actualizacion de estado de evaluacion","Solicitud: "+id+". Estado anterior: "+estadoAnterior+". Nuevo estado: "+guardada.estado()+". Fecha: "+java.time.LocalDate.now(java.time.ZoneId.of("America/Santiago")),id);}return guardada;}
 @org.springframework.transaction.annotation.Transactional
 public void eliminar(UUID id){if(AccesoEvaluador.esEvaluador()) throw AccesoEvaluador.prohibido(); var s=bloquear(id);historial.registrar(id,"ELIMINACION","Solicitud eliminada. Estado anterior: "+s.estado());repo.eliminar(id);}
 @org.springframework.transaction.annotation.Transactional
 public Solicitud fijarPlazo(UUID id, java.time.LocalDate fecha){
  if(AccesoEvaluador.esEvaluador()) throw AccesoEvaluador.prohibido();
  var s=bloquear(id);
  if(fecha!=null && s.fechaSolicitud()!=null && fecha.isBefore(s.fechaSolicitud()))
   throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"El plazo no puede ser anterior a la solicitud");
  var antes=SolicitudHistorialService.Snapshot.de(s);
  s.fijarFechaLimite(fecha);
  var guardada=repo.guardar(s);
  historial.cambios(id,antes,SolicitudHistorialService.Snapshot.de(guardada));
  return guardada;
 }
 public List<cl.aquachile.backend.solicitud.entity.SolicitudHistorial> historial(UUID id){
  if(AccesoEvaluador.esEvaluador()) obtener(id);
  return historial.porSolicitud(id);
 }
 public List<cl.aquachile.backend.solicitud.entity.SolicitudHistorial> historialReciente(){
  if(AccesoEvaluador.esEvaluador()) throw AccesoEvaluador.prohibido();
  return historial.recientes();
 }
}
