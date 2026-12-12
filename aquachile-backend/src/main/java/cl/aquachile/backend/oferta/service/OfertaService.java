package cl.aquachile.backend.oferta.service;

import cl.aquachile.backend.oferta.dto.OfertaRequest;
import cl.aquachile.backend.oferta.entity.Oferta;
import cl.aquachile.backend.oferta.repository.OfertaRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class OfertaService {

    private final OfertaRepository repo;


    public OfertaService(
            OfertaRepository repo) {

        this.repo = repo;
    }


    // LISTAR

    public List<Oferta> listar() {

        return repo.listar();
    }


    // OBTENER

    public Oferta obtener(
            UUID id) {

        return repo
                .obtener(id)
                .orElseThrow(
                        () ->
                                new ResponseStatusException(
                                        HttpStatus.NOT_FOUND,
                                        "Oferta no encontrada"
                                )
                );
    }


    // CREAR

    public Oferta crear(
            OfertaRequest request) {

        Oferta oferta =
                construir(
                        UUID.randomUUID(),
                        request,
                        null
                );


        return repo.guardar(
                oferta
        );
    }


    // ACTUALIZAR

    public Oferta actualizar(
            UUID id,
            OfertaRequest request) {

        Oferta anterior =
                obtener(id);


        Oferta actualizada =
                construir(
                        id,
                        request,
                        anterior
                );


        return repo.guardar(
                actualizada
        );
    }


    // CONSTRUIR OFERTA

    private Oferta construir(
            UUID id,
            OfertaRequest request,
            Oferta anterior) {


        // ESTADO

        String estado =
                obtenerEstado(
                        request,
                        anterior
                );


        // CUPOS / VACANTES

        Integer cupos =
                request.cupos();


        /*
         * Una oferta PUBLICADA debe
         * tener al menos una vacante.
         */
        if (
                "PUBLICADA".equals(estado)
                &&
                (
                        cupos == null
                        ||
                        cupos <= 0
                )
        ) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Una oferta publicada debe tener al menos una vacante disponible"
            );
        }


        // BOOLEAN PUBLICADA

        boolean publicada =
                "PUBLICADA".equals(
                        estado
                );


        // FECHA DE PUBLICACIÓN

        LocalDate fechaPublicacion =
                obtenerFechaPublicacion(
                        request,
                        anterior,
                        estado
                );


        // FECHA DE CIERRE

        LocalDate fechaCierre =
                obtenerFechaCierre(
                        request,
                        anterior,
                        estado
                );


        // MOTIVO DE CIERRE

        String motivoCierre =
                obtenerMotivoCierre(
                        request,
                        estado
                );


        // CREAR ENTIDAD

        return new Oferta(

                id,

                request
                        .titulo()
                        .trim(),

                request
                        .descripcion()
                        .trim(),

                request
                        .ubicacion()
                        .trim(),

                publicada,

                request
                        .categoria()
                        .trim(),

                request
                        .familiaCargo()
                        .trim(),

                request
                        .modalidad()
                        .trim()
                        .toUpperCase(
                                Locale.ROOT
                        ),

                estado,

                fechaPublicacion,

                fechaCierre,

                cupos,

                limpiar(
                        request
                                .funcionesPrincipales()
                ),

                limpiar(
                        request
                                .requisitos()
                ),

                limpiar(
                        request
                                .beneficios()
                ),

                limpiar(
                        request
                                .rangoSalarial()
                ),

                motivoCierre
        );
    }


    // DETERMINAR ESTADO

    private String obtenerEstado(
            OfertaRequest request,
            Oferta anterior) {


        String estado =
                request.estadoGestion();


        /*
         * Compatibilidad temporal con
         * el frontend anterior.
         *
         * Si estadoGestion todavía
         * no viene informado:
         */
        if (
                estado == null
                ||
                estado.isBlank()
        ) {

            /*
             * El frontend antiguo
             * marcaba publicada = true.
             */
            if (
                    request.publicada()
            ) {

                return "PUBLICADA";
            }


            /*
             * Si anteriormente estaba cerrada,
             * mantenemos ese estado.
             */
            if (
                    anterior != null
                    &&
                    "CERRADA".equals(
                            anterior.estadoGestion()
                    )
            ) {

                return "CERRADA";
            }


            /*
             * Nueva oferta no publicada:
             * comienza como BORRADOR.
             */
            return "BORRADOR";
        }


        estado =
                estado
                        .trim()
                        .toUpperCase(
                                Locale.ROOT
                        );


        if (
                !estado.equals("BORRADOR")
                &&
                !estado.equals("PUBLICADA")
                &&
                !estado.equals("DESPUBLICADA")
                &&
                !estado.equals("CERRADA")
        ) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Estado de oferta no válido"
            );
        }


        return estado;
    }


    // FECHA PUBLICACIÓN

    private LocalDate obtenerFechaPublicacion(
            OfertaRequest request,
            Oferta anterior,
            String estado) {


        /*
         * Si el formulario envía una fecha,
         * la respetamos.
         */
        if (
                request.fechaPublicacion()
                != null
        ) {

            return request
                    .fechaPublicacion();
        }


        /*
         * Si ya había sido publicada,
         * conservamos su fecha original.
         */
        if (
                anterior != null
                &&
                anterior.fechaPublicacion()
                != null
        ) {

            return anterior
                    .fechaPublicacion();
        }


        /*
         * Primera publicación:
         * fecha actual.
         */
        if (
                "PUBLICADA".equals(
                        estado
                )
        ) {

            return LocalDate.now();
        }


        /*
         * Borrador nuevo.
         */
        return null;
    }


    // FECHA DE CIERRE

    private LocalDate obtenerFechaCierre(
            OfertaRequest request,
            Oferta anterior,
            String estado) {


        /*
         * Solo una oferta CERRADA
         * tiene fecha de cierre.
         */
        if (
                !"CERRADA".equals(
                        estado
                )
        ) {

            return null;
        }


        /*
         * Si viene explícitamente,
         * usamos esa fecha.
         */
        if (
                request.fechaCierre()
                != null
        ) {

            return request
                    .fechaCierre();
        }


        /*
         * Si ya estaba cerrada,
         * mantenemos su fecha.
         */
        if (
                anterior != null
                &&
                "CERRADA".equals(
                        anterior.estadoGestion()
                )
                &&
                anterior.fechaCierre()
                != null
        ) {

            return anterior
                    .fechaCierre();
        }


        /*
         * Se acaba de cerrar ahora.
         */
        return LocalDate.now();
    }


    // MOTIVO DE CIERRE

    private String obtenerMotivoCierre(
            OfertaRequest request,
            String estado) {


        /*
         * Si la oferta no está cerrada,
         * no tiene motivo de cierre.
         */
        if (
                !"CERRADA".equals(
                        estado
                )
        ) {

            return null;
        }


        String motivo =
                request.motivoCierre();


        if (
                motivo == null
                ||
                motivo.isBlank()
        ) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Debes indicar el motivo de cierre de la oferta"
            );
        }


        motivo =
                motivo
                        .trim()
                        .toUpperCase(
                                Locale.ROOT
                        );


        if (
                !motivo.equals(
                        "SIN_CUPOS"
                )
                &&
                !motivo.equals(
                        "DECISION_ADMINISTRATIVA"
                )
        ) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El motivo de cierre debe ser SIN_CUPOS o DECISION_ADMINISTRATIVA"
            );
        }


        return motivo;
    }


    // LIMPIAR TEXTOS OPCIONALES

    private String limpiar(
            String valor) {

        if (valor == null) {

            return null;
        }


        String limpio =
                valor.trim();


        return limpio.isEmpty()
                ? null
                : limpio;
    }


    // ELIMINAR

    public void eliminar(
            UUID id) {

        obtener(id);

        repo.eliminar(id);
    }
}