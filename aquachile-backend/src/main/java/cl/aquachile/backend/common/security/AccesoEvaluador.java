package cl.aquachile.backend.common.security;

import cl.aquachile.backend.solicitud.entity.Solicitud;
import cl.aquachile.backend.solicitud.repository.SolicitudRepository;
import cl.aquachile.backend.postulacion.repository.PostulacionRepository;
import cl.aquachile.backend.usuario.entity.Rol;
import cl.aquachile.backend.usuario.repository.UsuarioRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import java.util.*;
import java.util.stream.Collectors;

@Component
public class AccesoEvaluador {
    private final UsuarioRepository usuarios;
    private final SolicitudRepository solicitudes;
    private final PostulacionRepository postulaciones;

    public AccesoEvaluador(UsuarioRepository usuarios, SolicitudRepository solicitudes,
                           PostulacionRepository postulaciones) {
        this.usuarios = usuarios;
        this.solicitudes = solicitudes;
        this.postulaciones = postulaciones;
    }
    public static boolean esEvaluador() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.isAuthenticated() && auth.getAuthorities().stream()
                .anyMatch(a -> "ROLE_EVALUADOR".equals(a.getAuthority()));
    }
    public static ResponseStatusException prohibido() {
        return new ResponseStatusException(HttpStatus.FORBIDDEN, "Registro no asignado o acción no permitida");
    }
    public UUID evaluadorId() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (!esEvaluador()) throw prohibido();
        return usuarios.findByCorreoIgnoreCase(auth.getName())
                .filter(u -> u.activo() && u.rol() == Rol.EVALUADOR)
                .map(u -> u.id()).orElseThrow(AccesoEvaluador::prohibido);
    }
    public List<Solicitud> solicitudesPropias() {
        return solicitudes.findByEvaluadorId(evaluadorId());
    }
    public Set<UUID> postulacionesPropias() {
        return solicitudesPropias().stream().map(Solicitud::postulacionId).collect(Collectors.toSet());
    }
    public Set<UUID> postulantesPropios() {
        return postulaciones.findAllById(postulacionesPropias()).stream()
                .map(p -> p.postulanteId()).collect(Collectors.toSet());
    }
    public void solicitud(Solicitud s) {
        if (esEvaluador() && !Objects.equals(s.evaluadorId(), evaluadorId())) throw prohibido();
    }
    public void solicitud(UUID id) {
        if (esEvaluador()) {
            var s = solicitudes.findById(id).orElseThrow(AccesoEvaluador::prohibido);
            solicitud(s);
        }
    }
    public void postulacion(UUID id) {
        if (esEvaluador() && !solicitudes.existsByPostulacionIdAndEvaluadorId(id, evaluadorId())) throw prohibido();
    }
    public void postulante(UUID id) {
        if (esEvaluador() && !postulantesPropios().contains(id)) throw prohibido();
    }
}
