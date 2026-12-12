package cl.aquachile.backend.archivo.entity;
import jakarta.persistence.*;
import java.util.UUID;
import java.time.Instant;
@Entity @Table(name="documento_carpeta")
public class DocumentoCarpeta {
 @Id private UUID id;
 @Column(nullable=false) private UUID postulacionId;
 @Column(nullable=false) private String tipo;
 @Column(nullable=false) private String nombre;
 @Column(nullable=false) private String autor;
 @Column(nullable=false) private Instant fecha;
 private boolean consentimiento;
 @Column(nullable=false,columnDefinition="bytea") private byte[] contenido;
 protected DocumentoCarpeta() {}
 public DocumentoCarpeta(UUID p,String t,String n,String a,boolean c,byte[] bytes){id=UUID.randomUUID();postulacionId=p;tipo=t;nombre=n;autor=a;fecha=Instant.now();consentimiento=c;contenido=bytes;}
 public UUID id(){return id;} public UUID postulacionId(){return postulacionId;} public String tipo(){return tipo;} public String nombre(){return nombre;} public String autor(){return autor;} public Instant fecha(){return fecha;} public boolean consentimiento(){return consentimiento;} public byte[] contenido(){return contenido;}
}
