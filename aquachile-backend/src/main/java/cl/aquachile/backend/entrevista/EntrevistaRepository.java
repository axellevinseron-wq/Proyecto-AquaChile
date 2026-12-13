package cl.aquachile.backend.entrevista;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;
public interface EntrevistaRepository extends JpaRepository<Entrevista,UUID> {}
