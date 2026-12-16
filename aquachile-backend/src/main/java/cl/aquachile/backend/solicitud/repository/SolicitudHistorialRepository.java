package cl.aquachile.backend.solicitud.repository;

import cl.aquachile.backend.solicitud.entity.SolicitudHistorial;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Pageable;
import java.util.*;

public interface SolicitudHistorialRepository extends JpaRepository<SolicitudHistorial,UUID> {
    List<SolicitudHistorial> findBySolicitudIdOrderByFechaDesc(UUID solicitudId);
    List<SolicitudHistorial> findAllByOrderByFechaDesc(Pageable page);
}
