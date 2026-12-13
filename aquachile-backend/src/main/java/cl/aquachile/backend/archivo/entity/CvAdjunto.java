
package cl.aquachile.backend.archivo.entity;

import jakarta.persistence.*;
import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.JsonIgnore;
import java.util.UUID;

@JsonAutoDetect(fieldVisibility = JsonAutoDetect.Visibility.ANY)
@Entity
@Table(name = "cv_adjunto")
public class CvAdjunto {

    @Id
    private UUID id;

    @Column(name = "postulacion_id", nullable = false, unique = true)
    private UUID postulacionId;

    @Column(name = "nombre_archivo", nullable = false)
    private String nombreArchivo;

    @Column(name = "ruta_relativa", nullable = false)
    private String rutaRelativa;

    @JsonIgnore
    @Column(name = "contenido", columnDefinition = "bytea")
    private byte[] contenido;

    protected CvAdjunto() {
    }

    // Constructor compatible con el código anterior.
    public CvAdjunto(
            UUID id,
            UUID postulacionId,
            String nombreArchivo,
            String rutaRelativa
    ) {
        this(id, postulacionId, nombreArchivo, rutaRelativa, null);
    }

    // Constructor para almacenamiento persistente.
    public CvAdjunto(
            UUID id,
            UUID postulacionId,
            String nombreArchivo,
            String rutaRelativa,
            byte[] contenido
    ) {
        this.id = id;
        this.postulacionId = postulacionId;
        this.nombreArchivo = nombreArchivo;
        this.rutaRelativa = rutaRelativa;
        this.contenido = contenido;
    }

    public UUID id() {
        return id;
    }

    public UUID postulacionId() {
        return postulacionId;
    }

    public String nombreArchivo() {
        return nombreArchivo;
    }

    public String rutaRelativa() {
        return rutaRelativa;
    }

    @JsonIgnore
    public byte[] contenido() {
        return contenido;
    }

    public boolean tieneContenido() {
        return contenido != null && contenido.length > 0;
    }

    public void guardarContenido(byte[] contenido) {
        this.contenido = contenido;
    }
}
