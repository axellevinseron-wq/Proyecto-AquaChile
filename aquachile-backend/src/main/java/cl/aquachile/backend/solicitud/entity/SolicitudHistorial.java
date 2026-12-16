package cl.aquachile.backend.solicitud.entity;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name="solicitud_historial", indexes=@Index(name="idx_historial_solicitud_fecha", columnList="solicitud_id,fecha"))
@JsonAutoDetect(fieldVisibility=JsonAutoDetect.Visibility.ANY)
public class SolicitudHistorial {
    @Id private UUID id;
    @Column(name="solicitud_id", nullable=false, updatable=false) private UUID solicitudId;
    @Column(nullable=false, updatable=false) private Instant fecha;
    @Column(nullable=false, updatable=false, length=254) private String actor;
    @Column(nullable=false, updatable=false, length=40) private String accion;
    @Column(nullable=false, updatable=false, columnDefinition="text") private String detalle;
    protected SolicitudHistorial() {}
    public SolicitudHistorial(UUID solicitudId,String actor,String accion,String detalle) {
        this.id=UUID.randomUUID(); this.solicitudId=solicitudId; this.fecha=Instant.now();
        this.actor=actor; this.accion=accion; this.detalle=detalle;
    }
    public UUID id(){return id;}
    public UUID solicitudId(){return solicitudId;}
    public Instant fecha(){return fecha;}
    public String actor(){return actor;}
    public String accion(){return accion;}
    public String detalle(){return detalle;}
}
