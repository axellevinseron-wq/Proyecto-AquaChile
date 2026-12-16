package cl.aquachile.backend.dashboard.service;

import cl.aquachile.backend.entrevista.*;
import cl.aquachile.backend.oferta.repository.OfertaRepository;
import cl.aquachile.backend.postulacion.repository.PostulacionRepository;
import cl.aquachile.backend.postulante.repository.PostulanteRepository;
import cl.aquachile.backend.solicitud.entity.Solicitud;
import cl.aquachile.backend.solicitud.repository.SolicitudRepository;
import cl.aquachile.backend.usuario.entity.Rol;
import cl.aquachile.backend.usuario.repository.UsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.*;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class JefaturaService {
    private final SolicitudRepository solicitudes;
    private final EntrevistaRepository entrevistas;
    private final UsuarioRepository usuarios;
    private final PostulacionRepository postulaciones;
    private final PostulanteRepository postulantes;
    private final OfertaRepository ofertas;

    public JefaturaService(SolicitudRepository solicitudes, EntrevistaRepository entrevistas,
                           UsuarioRepository usuarios, PostulacionRepository postulaciones,
                           PostulanteRepository postulantes, OfertaRepository ofertas) {
        this.solicitudes=solicitudes;this.entrevistas=entrevistas;this.usuarios=usuarios;
        this.postulaciones=postulaciones;this.postulantes=postulantes;this.ofertas=ofertas;
    }
    public record Fila(UUID id,String candidato,String oferta,UUID evaluadorId,String evaluador,String estado,
                       LocalDate fechaSolicitud,LocalDate fechaLimite,LocalDate fechaEvaluacion,String plazo) {}
    public record Carga(UUID evaluadorId,String nombre,boolean activo,long pendientes,long enProceso,long finalizadas,long vencidas) {}
    public record Reunion(UUID solicitudId,String candidato,String evaluador,String inicio,String fin,String estado) {}
    public record Resumen(LocalDate fechaConsulta,long total,long pendientes,long enProceso,long finalizadas,
                          long otrosEstados,long vencidas,long sinPlazo,long sinAsignar,
                          List<Carga> carga,List<Fila> solicitudes,List<Reunion> entrevistas) {}

    private static boolean abierta(String estado){return !"FINALIZADA".equals(estado);}
    static String plazo(Solicitud s,LocalDate hoy){
        if(!abierta(s.estado())) return "FINALIZADA";
        if(s.fechaLimite()==null) return "SIN_PLAZO";
        if(s.fechaLimite().isBefore(hoy)) return "VENCIDA";
        if(s.fechaLimite().isEqual(hoy)) return "VENCE_HOY";
        return "VIGENTE";
    }
    private static long contar(List<Fila> filas,String estado){
        return filas.stream().filter(s->estado.equals(s.estado())).count();
    }
    private static boolean futura(String inicio,LocalDateTime ahora){
        if(inicio==null) return false;
        try{return !LocalDateTime.parse(inicio).isBefore(ahora);}
        catch(java.time.format.DateTimeParseException e){return false;}
    }
    @Transactional(readOnly=true)
    public Resumen consultar(){
        var ahora=LocalDateTime.now(ZoneId.of("America/Santiago"));
        return calcular(ahora);
    }
    Resumen calcular(LocalDateTime ahora){
        var hoy=ahora.toLocalDate();
        var personas=postulantes.findAll().stream().collect(Collectors.toMap(p->p.id(),Function.identity()));
        var cargos=ofertas.findAll().stream().collect(Collectors.toMap(o->o.id(),Function.identity()));
        var posts=postulaciones.findAll().stream().collect(Collectors.toMap(p->p.id(),Function.identity()));
        var cuentas=usuarios.findAll().stream().collect(Collectors.toMap(u->u.id(),Function.identity()));
        List<Fila> filas=solicitudes.findAll().stream().map(s->{
            var p=posts.get(s.postulacionId());
            var persona=p==null?null:personas.get(p.postulanteId());
            var oferta=p==null?null:cargos.get(p.ofertaId());
            var responsable=cuentas.get(s.evaluadorId());
            return new Fila(s.id(),persona==null?"Postulante no disponible":persona.nombre(),
                    oferta==null?"Oferta no disponible":oferta.titulo(),s.evaluadorId(),
                    s.evaluadorId()==null?"Sin asignar":responsable==null?"Usuario no disponible":responsable.nombre(),
                    Objects.toString(s.estado(),"SIN_ESTADO"),s.fechaSolicitud(),s.fechaLimite(),s.fechaEvaluacion(),plazo(s,hoy));
        }).sorted(Comparator.comparing(Fila::fechaLimite,Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparing(Fila::id)).toList();
        Set<UUID> responsables=new HashSet<>();
        cuentas.values().stream().filter(u->u.rol()==Rol.EVALUADOR).forEach(u->responsables.add(u.id()));
        filas.stream().map(Fila::evaluadorId).filter(Objects::nonNull).forEach(responsables::add);
        var carga=responsables.stream().map(id->{
            var u=cuentas.get(id);
            var propias=filas.stream().filter(s->id.equals(s.evaluadorId())).toList();
            return new Carga(id,u==null?"Usuario no disponible":u.nombre(),u!=null&&u.activo(),
                    contar(propias,"PENDIENTE"),contar(propias,"EN_PROCESO"),contar(propias,"FINALIZADA"),
                    propias.stream().filter(s->"VENCIDA".equals(s.plazo())).count());
        }).sorted(Comparator.comparing(Carga::nombre).thenComparing(Carga::evaluadorId)).toList();
        var porId=filas.stream().collect(Collectors.toMap(Fila::id,Function.identity()));
        var reuniones=entrevistas.findAll().stream()
                .filter(e->porId.containsKey(e.solicitudId)&&futura(e.inicio,ahora))
                .sorted(Comparator.comparing(e->LocalDateTime.parse(e.inicio)))
                .map(e->{var s=porId.get(e.solicitudId);
                    return new Reunion(e.solicitudId,s.candidato(),s.evaluador(),e.inicio,e.fin,e.estado);}).toList();
        long p=contar(filas,"PENDIENTE"), en=contar(filas,"EN_PROCESO"), f=contar(filas,"FINALIZADA");
        return new Resumen(hoy,filas.size(),p,en,f,filas.size()-p-en-f,
                filas.stream().filter(s->"VENCIDA".equals(s.plazo())).count(),
                filas.stream().filter(s->"SIN_PLAZO".equals(s.plazo())).count(),
                filas.stream().filter(s->abierta(s.estado())&&s.evaluadorId()==null).count(),
                carga,filas,reuniones);
    }
}
