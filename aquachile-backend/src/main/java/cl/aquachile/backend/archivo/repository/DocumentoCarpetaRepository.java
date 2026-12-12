package cl.aquachile.backend.archivo.repository;
import cl.aquachile.backend.archivo.entity.DocumentoCarpeta;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface DocumentoCarpetaRepository extends JpaRepository<DocumentoCarpeta,UUID> {
 List<DocumentoCarpeta> findByPostulacionIdOrderByFechaDesc(UUID id);
 Optional<DocumentoCarpeta> findByIdAndPostulacionId(UUID id,UUID postulacionId);
}
