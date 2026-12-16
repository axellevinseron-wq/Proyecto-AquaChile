package cl.aquachile.backend.solicitud.service;

import cl.aquachile.backend.solicitud.entity.*;
import cl.aquachile.backend.solicitud.repository.SolicitudHistorialRepository;
import cl.aquachile.backend.usuario.repository.UsuarioRepository;
import cl.aquachile.backend.entrevista.*;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.util.*;

@Service
public class SolicitudHistorialService {
    private final SolicitudHistorialRepository repo;
    private final UsuarioRepository usuarios;
    private final EntrevistaRepository entrevistas;
    public SolicitudHistorialService(SolicitudHistorialRepository repo, UsuarioRepository usuarios, EntrevistaRepository entrevistas){
        this.repo=repo;this.usuarios=usuarios;this.entrevistas=entrevistas;
    }
    public record Snapshot(UUID postulacion, UUID evaluador, String estado, String observaciones,
                           LocalDate fechaSolicitud, LocalDate fechaEvaluacion, LocalDate fechaLimite) {
        public static Snapshot de(Solicitud s){
            return new Snapshot(s.postulacionId(),s.evaluadorId(),s.estado(),s.observaciones(),
                    s.fechaSolicitud(),s.fechaEvaluacion(),s.fechaLimite());
        }
    }
    private String actor(){
        var auth=SecurityContextHolder.getContext().getAuthentication();
        return auth==null ? "SISTEMA" : auth.getName();
    }
    public void registrar(UUID id,String accion,String detalle){
        repo.save(new SolicitudHistorial(id,actor(),accion,detalle));
    }
    private String responsable(UUID id){
        if(id==null) return "Sin asignar";
        return usuarios.findById(id).map(u->u.nombre()+" ("+id+")").orElse(id.toString());
    }
    private static String valor(Object v){return Objects.toString(v,"Sin registrar");}
    public void creado(Solicitud s){
        registrar(s.id(),"CREACION","Estado: "+valor(s.estado())+" | Responsable: "+responsable(s.evaluadorId())+
                " | Postulación: "+s.postulacionId());
    }
    public void cambios(UUID id, Snapshot anterior, Snapshot nuevo){
        if(!Objects.equals(anterior.estado(),nuevo.estado()))
            registrar(id,"ESTADO",valor(anterior.estado())+" → "+valor(nuevo.estado()));
        if(!Objects.equals(anterior.evaluador(),nuevo.evaluador()))
            registrar(id,"ASIGNACION",responsable(anterior.evaluador())+" → "+responsable(nuevo.evaluador()));
        if(!Objects.equals(Objects.toString(anterior.observaciones(),""),Objects.toString(nuevo.observaciones(),"")))
            registrar(id,"OBSERVACIONES","Se modificaron las observaciones; no se duplicó su contenido sensible.");
        if(!Objects.equals(anterior.postulacion(),nuevo.postulacion()))
            registrar(id,"POSTULACION",valor(anterior.postulacion())+" → "+valor(nuevo.postulacion()));
        if(!Objects.equals(anterior.fechaSolicitud(),nuevo.fechaSolicitud()))
            registrar(id,"FECHA_SOLICITUD",valor(anterior.fechaSolicitud())+" → "+valor(nuevo.fechaSolicitud()));
        if(!Objects.equals(anterior.fechaEvaluacion(),nuevo.fechaEvaluacion()))
            registrar(id,"FECHA_EVALUACION",valor(anterior.fechaEvaluacion())+" → "+valor(nuevo.fechaEvaluacion()));
        if(!Objects.equals(anterior.fechaLimite(),nuevo.fechaLimite()))
            registrar(id,"PLAZO",valor(anterior.fechaLimite())+" → "+valor(nuevo.fechaLimite()));
    }
    @Transactional
    public void guardarEntrevista(Entrevista e,String antesInicio,String antesFin,String antesInvitados){
        entrevistas.save(e);
        if(!Objects.equals(antesInicio,e.inicio)||!Objects.equals(antesFin,e.fin)||!Objects.equals(antesInvitados,e.participantes)){
            registrar(e.solicitudId, antesInicio==null?"ENTREVISTA_AGENDADA":"ENTREVISTA_REPROGRAMADA",
                    valor(antesInicio)+" → "+valor(e.inicio)+" | Término: "+valor(e.fin));
        }
    }
    public List<SolicitudHistorial> porSolicitud(UUID id){return repo.findBySolicitudIdOrderByFechaDesc(id);}
    public List<SolicitudHistorial> recientes(){return repo.findAllByOrderByFechaDesc(PageRequest.of(0,100));}
}
