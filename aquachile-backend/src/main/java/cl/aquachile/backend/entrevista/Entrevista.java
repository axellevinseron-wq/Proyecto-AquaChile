package cl.aquachile.backend.entrevista;
import jakarta.persistence.*;
import java.util.UUID;
@Entity
public class Entrevista {
 @Id public UUID solicitudId;
 public String eventoId, meet, calendario, inicio, fin, estado;
 @Column(length=1000) public String participantes;
 public Entrevista() {}
}
