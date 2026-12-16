package cl.aquachile.backend.solicitud.repository;
import cl.aquachile.backend.solicitud.entity.Solicitud;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface SolicitudRepository extends JpaRepository<Solicitud, UUID> {
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select s from Solicitud s where s.id = :id")
    Optional<Solicitud> bloquear(@org.springframework.data.repository.query.Param("id") UUID id);
    List<Solicitud> findByEvaluadorId(UUID evaluadorId);
    boolean existsByPostulacionIdAndEvaluadorId(UUID postulacionId, UUID evaluadorId);
    default List<Solicitud> listar() { return findAll(); }
    default Optional<Solicitud> obtener(UUID id) { return findById(id); }
    default Solicitud guardar(Solicitud value) { return save(value); }
    default void eliminar(UUID id) { deleteById(id); }
}
