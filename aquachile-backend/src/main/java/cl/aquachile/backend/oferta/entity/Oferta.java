package cl.aquachile.backend.oferta.entity;

import jakarta.persistence.*;

import com.fasterxml.jackson.annotation.JsonAutoDetect;

import java.time.LocalDate;
import java.util.UUID;

@JsonAutoDetect(
    fieldVisibility =
        JsonAutoDetect.Visibility.ANY
)

@Entity
@Table(name = "oferta")
public class Oferta {

    @Id
    private UUID id;


    @Column(nullable = false)
    private String titulo;


    @Column(columnDefinition = "text")
    private String descripcion;


    private String ubicacion;


    /*
     * Se mantiene para compatibilidad
     * con el proyecto actual.
     *
     * Solo será true cuando:
     *
     * estadoGestion = PUBLICADA
     */
    private boolean publicada;


    /*
     * Area general.
     *
     * Ej:
     * Operaciones
     * Tecnología
     * Personas
     */
    private String categoria;


    /*
     * Familia específica del cargo.
     *
     * Ej:
     * Logística y Distribución
     * Datos y Analítica
     * Personas y Cultura
     */
    private String familiaCargo;


    /*
     * PRESENCIAL
     * HIBRIDA
     * REMOTA
     */
    private String modalidad;


    /*
     * BORRADOR
     * PUBLICADA
     * DESPUBLICADA
     * CERRADA
     */
    private String estadoGestion;


    private LocalDate fechaPublicacion;


    private LocalDate fechaCierre;


    /*
     * Cantidad de vacantes disponibles.
     */
    private Integer cupos;


    @Column(columnDefinition = "text")
    private String funcionesPrincipales;


    @Column(columnDefinition = "text")
    private String requisitos;


    @Column(columnDefinition = "text")
    private String beneficios;


    private String rangoSalarial;


    /*
     * Solo se utiliza cuando la oferta
     * está CERRADA.
     *
     * SIN_CUPOS
     * DECISION_ADMINISTRATIVA
     */
    private String motivoCierre;


    protected Oferta() {
    }


    /*
     * Constructor antiguo.
     *
     * se mantiene para evitar romper
     * otras partes del proyecto.
     */
    public Oferta(
            UUID id,
            String titulo,
            String descripcion,
            String ubicacion,
            boolean publicada) {

        this(
            id,
            titulo,
            descripcion,
            ubicacion,
            publicada,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null
        );
    }


    public Oferta(
            UUID id,
            String titulo,
            String descripcion,
            String ubicacion,
            boolean publicada,
            String categoria,
            String familiaCargo,
            String modalidad,
            String estadoGestion,
            LocalDate fechaPublicacion,
            LocalDate fechaCierre,
            Integer cupos,
            String funcionesPrincipales,
            String requisitos,
            String beneficios,
            String rangoSalarial,
            String motivoCierre) {

        this.id = id;

        this.titulo = titulo;

        this.descripcion = descripcion;

        this.ubicacion = ubicacion;

        this.publicada = publicada;

        this.categoria = categoria;

        this.familiaCargo = familiaCargo;

        this.modalidad = modalidad;

        this.estadoGestion = estadoGestion;

        this.fechaPublicacion =
            fechaPublicacion;

        this.fechaCierre =
            fechaCierre;

        this.cupos = cupos;

        this.funcionesPrincipales =
            funcionesPrincipales;

        this.requisitos =
            requisitos;

        this.beneficios =
            beneficios;

        this.rangoSalarial =
            rangoSalarial;

        this.motivoCierre =
            motivoCierre;
    }


    public UUID id() {
        return id;
    }


    public String titulo() {
        return titulo;
    }


    public String descripcion() {
        return descripcion;
    }


    public String ubicacion() {
        return ubicacion;
    }


    public boolean publicada() {
        return publicada;
    }


    public String categoria() {
        return categoria;
    }


    public String familiaCargo() {
        return familiaCargo;
    }


    public String modalidad() {
        return modalidad;
    }


    public String estadoGestion() {

        /*
         * Compatibilidad con ofertas antiguas
         * de la base de datos.
         */

        if (
            estadoGestion == null ||
            estadoGestion.isBlank()
        ) {

            return publicada
                ? "PUBLICADA"
                : "DESPUBLICADA";
        }

        return estadoGestion;
    }


    public LocalDate fechaPublicacion() {
        return fechaPublicacion;
    }


    public LocalDate fechaCierre() {
        return fechaCierre;
    }


    public Integer cupos() {
        return cupos;
    }


    public String funcionesPrincipales() {
        return funcionesPrincipales;
    }


    public String requisitos() {
        return requisitos;
    }


    public String beneficios() {
        return beneficios;
    }


    public String rangoSalarial() {
        return rangoSalarial;
    }


    public String motivoCierre() {
        return motivoCierre;
    }
}