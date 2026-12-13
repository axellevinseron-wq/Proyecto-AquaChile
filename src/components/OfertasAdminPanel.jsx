import { useEffect, useState } from "react";
import { apiFetch } from "../apiClient";
import {validarOferta,erroresDesdeApi,} from "../validacionesFormularios";


// CONVERSIONES API a FRONTEND

const MODALIDAD_DESDE_API = {
  PRESENCIAL: "Presencial",
  HIBRIDA: "Híbrida",
  REMOTA: "Remota",
};

const MODALIDAD_HACIA_API = {
  Presencial: "PRESENCIAL",
  "Híbrida": "HIBRIDA",
  Hibrida: "HIBRIDA",
  Remota: "REMOTA",
};

const ESTADO_DESDE_API = {
  BORRADOR: "Borrador",
  PUBLICADA: "Publicada",
  DESPUBLICADA: "Despublicada",
  CERRADA: "Cerrada",
};

const ESTADO_HACIA_API = {
  Borrador: "BORRADOR",
  Publicada: "PUBLICADA",
  Despublicada: "DESPUBLICADA",
  Cerrada: "CERRADA",
};



// ADAPTAR OFERTA DEL BACKEND

const adaptar = (oferta) => ({
  ...oferta,

  area:
    oferta.categoria || "",

  familiaCargo:
    oferta.familiaCargo || "",

  modalidad:
    MODALIDAD_DESDE_API[
      oferta.modalidad
    ] ||
    oferta.modalidad ||
    "Presencial",

  estado:
    ESTADO_DESDE_API[
      oferta.estadoGestion
    ] ||
    (
      oferta.publicada
        ? "Publicada"
        : "Despublicada"
    ),

  fechaPublicacion:
    oferta.fechaPublicacion || "",

  fechaCierre:
    oferta.fechaCierre || "",

  cupos:
    oferta.cupos ?? "",

  funcionesPrincipales:
    oferta.funcionesPrincipales || "",

  requisitos:
    oferta.requisitos || "",

  beneficios:
    oferta.beneficios || "",

  rangoSalarial:
    oferta.rangoSalarial || "",

  motivoCierre:
    oferta.motivoCierre || "",
});


// ERRORES BACKEND → FRONTEND

function adaptarErroresApi(error) {

  const errores =
    erroresDesdeApi(error);

  // Backend usa categoria.
  // El formulario usa area.
  if (errores.categoria) {
    errores.area =
      errores.categoria;

    delete errores.categoria;
  }

  return errores;
}


// PETICIONES API

async function pedir(
  metodo,
  ruta,
  cuerpo
) {

  try {

    const path =
      ruta.replace(
        "/admin/",
        "/api/"
      );

    let body;


    if (cuerpo) {

      const estado =
        cuerpo.estado ||
        "Borrador";


      body =
        JSON.stringify({

          titulo:
            cuerpo.titulo?.trim(),

          categoria:
            cuerpo.area?.trim(),

          familiaCargo:
            cuerpo.familiaCargo?.trim(),

          ubicacion:
            cuerpo.ubicacion?.trim(),

          modalidad:
            MODALIDAD_HACIA_API[
              cuerpo.modalidad
            ] ||
            "PRESENCIAL",

          descripcion:
            cuerpo.descripcion?.trim(),

          requisitos:
            cuerpo.requisitos?.trim()
            || null,

          funcionesPrincipales:
            cuerpo.funcionesPrincipales?.trim()
            || null,

          beneficios:
            cuerpo.beneficios?.trim()
            || null,

          rangoSalarial:
            cuerpo.rangoSalarial?.trim()
            || null,

          estadoGestion:
            ESTADO_HACIA_API[
              estado
            ] ||
            "BORRADOR",

          publicada:
            estado ===
            "Publicada",

          fechaPublicacion:
            cuerpo.fechaPublicacion
            || null,

          fechaCierre:
            estado === "Cerrada"
              ? (
                  cuerpo.fechaCierre
                  || null
                )
              : null,

          cupos:
            cuerpo.cupos === ""
              ? null
              : Number(
                  cuerpo.cupos
                ),

          motivoCierre:
            estado === "Cerrada"
              ? (
                  cuerpo.motivoCierre
                  || null
                )
              : null,
        });
    }


    const datos =
      await apiFetch(
        path,
        {
          method:
            metodo === "PATCH"
              ? "PUT"
              : metodo,

          body,
        }
      );


    return {
      ok: true,

      datos:
        Array.isArray(datos)
          ? {
              items:
                ruta.includes(
                  "ofertas"
                )
                  ? datos.map(
                      adaptar
                    )
                  : datos,
            }
          : datos,
    };

  } catch (error) {

    return {
      ok: false,

      datos: {
        error:
          error.message,

        erroresCampos:
          adaptarErroresApi(
            error
          ),
      },
    };
  }
}

const CARGOS_POR_AREA = {
  Tecnología: [
    {
      titulo: "Desarrollador Backend Java",
      familiaCargo: "Desarrollo de Software",
    },
    {
      titulo: "Desarrollador Full Stack",
      familiaCargo: "Desarrollo de Software",
    },
    {
      titulo: "Analista de Datos Operacionales",
      familiaCargo: "Datos y Analítica",
    },
  ],

  Operaciones: [
    {
      titulo: "Analista de Logística",
      familiaCargo: "Logística y Distribución",
    },
    {
      titulo: "Analista de Abastecimiento",
      familiaCargo: "Abastecimiento y Compras",
    },
    {
      titulo: "Ingeniero de Procesos",
      familiaCargo: "Procesos y Mejora Continua",
    },
    {
      titulo: "Supervisor de Operaciones",
      familiaCargo: "Producción y Operaciones",
    },
  ],

  Mantención: [
    {
      titulo: "Técnico de Mantención",
      familiaCargo: "Mantención Industrial",
    },
    {
      titulo: "Ingeniero de Mantención",
      familiaCargo: "Mantención Industrial",
    },
  ],

  Personas: [
    {
      titulo: "Analista de Reclutamiento",
      familiaCargo: "Personas y Cultura",
    },
    {
      titulo: "Psicólogo Organizacional",
      familiaCargo: "Personas y Cultura",
    },
  ],

  "Administración y Finanzas": [
    {
      titulo: "Analista de Finanzas",
      familiaCargo: "Finanzas",
    },
    {
      titulo: "Analista de Control de Gestión",
      familiaCargo: "Control de Gestión",
    },
  ],
};

const AREAS = Object.keys(CARGOS_POR_AREA);


// FORMULARIO VACÍO

const FORMULARIO_VACIO = {

  titulo: "",

  area: "",

  familiaCargo: "",

  ubicacion: "",

  modalidad:
    "Presencial",

  descripcion: "",

  requisitos: "",

  funcionesPrincipales: "",

  beneficios: "",

  rangoSalarial: "",

  cupos: 1,

  /*
   * Una nueva oferta parte
   * como BORRADOR.
   */
  estado:
    "Borrador",

  fechaPublicacion: "",

  fechaCierre: "",

  motivoCierre: "",
};


// VALIDACIONES FRONTEND

function validarOfertaAdmin(
  formulario
) {

  const errores = {};


  if (
    !formulario.titulo?.trim()
  ) {

    errores.titulo =
      "El cargo es obligatorio.";

  } else if (
    formulario.titulo
      .trim()
      .length < 3
  ) {

    errores.titulo =
      "El cargo debe tener al menos 3 caracteres.";
  }


  if (
    !formulario.area?.trim()
  ) {

    errores.area =
      "El área es obligatoria.";
  }


  if (
    !formulario
      .familiaCargo
      ?.trim()
  ) {

    errores.familiaCargo =
      "La familia del cargo es obligatoria.";
  }


  if (
    !formulario
      .ubicacion
      ?.trim()
  ) {

    errores.ubicacion =
      "La ubicación es obligatoria.";
  }


  if (
    !formulario
      .descripcion
      ?.trim()
  ) {

    errores.descripcion =
      "La descripción es obligatoria.";
  }


  if (
    formulario.cupos === ""
    ||
    formulario.cupos === null
  ) {

    errores.cupos =
      "Indica la cantidad de vacantes.";

  } else if (
    Number(
      formulario.cupos
    ) < 0
  ) {

    errores.cupos =
      "Las vacantes no pueden ser negativas.";
  }


  if (
    formulario.estado ===
      "Publicada"
    &&
    Number(
      formulario.cupos
    ) <= 0
  ) {

    errores.cupos =
      "Una oferta publicada debe tener al menos una vacante.";
  }


  /*
   * Para la presentación conviene
   * tener estos datos siempre completos.
   */

  if (
    !formulario
      .funcionesPrincipales
      ?.trim()
  ) {

    errores.funcionesPrincipales =
      "Ingresa las funciones principales.";
  }


  if (
    !formulario
      .requisitos
      ?.trim()
  ) {

    errores.requisitos =
      "Ingresa los requisitos del cargo.";
  }


  if (
    !formulario
      .beneficios
      ?.trim()
  ) {

    errores.beneficios =
      "Ingresa los beneficios.";
  }


  if (
    !formulario
      .rangoSalarial
      ?.trim()
  ) {

    errores.rangoSalarial =
      "Ingresa la remuneración o rango salarial.";
  }


  /*
   * Si se cierra una oferta,
   * debe indicarse la razón.
   */
  if (
    formulario.estado ===
      "Cerrada"
    &&
    !formulario.motivoCierre
  ) {

    errores.motivoCierre =
      "Selecciona el motivo de cierre.";
  }


  return errores;
}


// ======================================================
// COMPONENTE
// ======================================================

function OfertasAdminPanel() {

  const [
    ofertas,
    setOfertas,
  ] =
    useState([]);

  const [
    postulaciones,
    setPostulaciones,
  ] =
    useState([]);

  const [
    formulario,
    setFormulario,
  ] =
    useState(
      FORMULARIO_VACIO
    );

  const [
    erroresCampos,
    setErroresCampos,
  ] =
    useState({});

  const [
    editando,
    setEditando,
  ] =
    useState(null);

  const [
    mostrarFormulario,
    setMostrarFormulario,
  ] =
    useState(false);

  const [
    cargando,
    setCargando,
  ] =
    useState(true);

  const [
    guardando,
    setGuardando,
  ] =
    useState(false);

  const [
    error,
    setError,
  ] =
    useState("");

  const [
    aviso,
    setAviso,
  ] =
    useState("");


  // ====================================================
  // CARGAR DATOS
  // ====================================================

  async function cargar() {

    const [
      respuestaOfertas,
      respuestaPostulaciones,
    ] =
      await Promise.all([

        pedir(
          "GET",
          "/admin/ofertas"
        ),

        pedir(
          "GET",
          "/admin/postulaciones"
        ),
      ]);


    if (
      !respuestaOfertas.ok
      ||
      !respuestaPostulaciones.ok
    ) {

      setError(
        respuestaOfertas
          .datos
          ?.error
        ??
        respuestaPostulaciones
          .datos
          ?.error
        ??
        "No se pudieron cargar los datos."
      );

      setCargando(false);

      return;
    }


    setOfertas(
      respuestaOfertas
        .datos
        .items
    );

    setPostulaciones(
      respuestaPostulaciones
        .datos
        .items
    );

    setError("");

    setCargando(false);
  }


  useEffect(() => {

    let activo = true;


    Promise.all([

      pedir(
        "GET",
        "/admin/ofertas"
      ),

      pedir(
        "GET",
        "/admin/postulaciones"
      ),

    ]).then(
      ([
        respuestaOfertas,
        respuestaPostulaciones,
      ]) => {

        if (!activo) {
          return;
        }


        if (
          !respuestaOfertas.ok
          ||
          !respuestaPostulaciones.ok
        ) {

          setError(
            respuestaOfertas
              .datos
              ?.error
            ??
            respuestaPostulaciones
              .datos
              ?.error
            ??
            "No se pudieron cargar los datos."
          );

          setCargando(false);

          return;
        }


        setOfertas(
          respuestaOfertas
            .datos
            .items
        );

        setPostulaciones(
          respuestaPostulaciones
            .datos
            .items
        );

        setCargando(false);
      }
    );


    return () => {
      activo = false;
    };

  }, []);


  // ====================================================
  // CAMBIAR CAMPO
  // ====================================================

  function cambiarCampo(evento) {

    const { name, value } =
      evento.target;


    setFormulario((actual) => {

      // Si cambia el área,
      // limpiamos cargo y familia.
      if (name === "area") {

        return {
          ...actual,
          area: value,
          titulo: "",
          familiaCargo: "",
        };
      }


      // Si cambia el cargo,
      // buscam automaticamente
      // su familia.
      if (name === "titulo") {

        const cargo =
          CARGOS_POR_AREA[
            actual.area
          ]?.find(
            (item) =>
              item.titulo === value
          );


        return {
          ...actual,
          titulo: value,
          familiaCargo:
            cargo?.familiaCargo || "",
        };
      }


      return {
        ...actual,
        [name]: value,
      };
    });


    setErroresCampos((actual) => ({
      ...actual,
      [name]: "",
    }));

    setError("");
    setAviso("");
  }


  // ====================================================
  // NUEVA OFERTA
  // ====================================================

  function iniciarNueva() {

    setEditando(null);

    setFormulario(
      FORMULARIO_VACIO
    );

    setErroresCampos({});

    setMostrarFormulario(
      true
    );

    setError("");

    setAviso("");
  }


  // ====================================================
  // EDITAR OFERTA
  // ====================================================

  function iniciarEdicion(
    oferta,
    estadoForzado = null
  ) {

    setEditando(
      oferta.id
    );


    setFormulario({

      titulo:
        oferta.titulo || "",

      area:
        oferta.area || "",

      familiaCargo:
        oferta.familiaCargo || "",

      ubicacion:
        oferta.ubicacion || "",

      modalidad:
        oferta.modalidad ||
        "Presencial",

      descripcion:
        oferta.descripcion || "",

      requisitos:
        oferta.requisitos || "",

      funcionesPrincipales:
        oferta.funcionesPrincipales || "",

      beneficios:
        oferta.beneficios || "",

      rangoSalarial:
        oferta.rangoSalarial || "",

      cupos:
        oferta.cupos ?? 0,

      estado:
        estadoForzado ||
        oferta.estado ||
        "Borrador",

      fechaPublicacion:
        oferta.fechaPublicacion || "",

      fechaCierre:
        oferta.fechaCierre || "",

      motivoCierre:
        estadoForzado ===
          "Cerrada"
          ? ""
          : (
              oferta.motivoCierre
              || ""
            ),
    });


    setErroresCampos({});

    setMostrarFormulario(
      true
    );

    setError("");

    setAviso("");
  }


  // ====================================================
  // GUARDAR
  // ====================================================

  async function guardar(
    evento
  ) {

    evento.preventDefault();


    const errores =
      validarOfertaAdmin(
        formulario
      );


    if (
      Object.keys(
        errores
      ).length > 0
    ) {

      setErroresCampos(
        errores
      );

      setError(
        "Revisa los datos de la oferta."
      );

      return;
    }


    setGuardando(true);

    setError("");

    setAviso("");

    setErroresCampos({});


    const eraEdicion =
      Boolean(editando);


    const respuesta =
      await pedir(

        eraEdicion
          ? "PATCH"
          : "POST",

        eraEdicion
          ? `/admin/ofertas/${editando}`
          : "/admin/ofertas",

        formulario
      );


    setGuardando(false);


    if (!respuesta.ok) {

      setErroresCampos(
        respuesta
          .datos
          ?.erroresCampos
        || {}
      );

      setError(
        respuesta
          .datos
          ?.error
        ??
        "No se pudo guardar la oferta."
      );

      return;
    }


    setMostrarFormulario(
      false
    );

    setEditando(null);

    setFormulario(
      FORMULARIO_VACIO
    );

    setErroresCampos({});


    setAviso(
      eraEdicion
        ? "Oferta actualizada correctamente."
        : "Oferta creada correctamente."
    );


    await cargar();
  }


  // ====================================================
  // PUBLICAR / DESPUBLICAR
  // ====================================================

  async function cambiarEstado(
    oferta,
    nuevoEstado
  ) {
    setAviso("");
    setError("");

    if (
      nuevoEstado ===
        "Publicada"
      &&
      Number(
        oferta.cupos
      ) <= 0
    ) {

      iniciarEdicion(
        oferta
      );

      setErroresCampos({
        cupos:
          "Debes tener al menos una vacante para publicar.",
      });

      setError(
        "Corrige las vacantes antes de publicar."
      );

      return;
    }


    const accion =
      nuevoEstado ===
        "Publicada"
        ? "publicar"
        : "despublicar";


    const mensajeConfirmacion =
      nuevoEstado === "Publicada"
        ? `¿Deseas publicar la oferta "${oferta.titulo}"?\n\nLa oferta quedará visible en el portal público.`
        : `¿Deseas despublicar la oferta "${oferta.titulo}"?\n\nLa oferta dejará de estar visible en el portal público, pero podrás volver a publicarla más adelante.`;

      setAviso("");
      setError("");
    const confirmar =
      window.confirm(
        mensajeConfirmacion
      );

    if (!confirmar) {
      return;
    }


    setGuardando(true);

    setError("");

    setAviso("");


    const respuesta =
      await pedir(
        "PATCH",
        `/admin/ofertas/${oferta.id}`,
        {
          ...oferta,
          estado:
            nuevoEstado,

          motivoCierre:
            "",
        }
      );


    setGuardando(false);


    if (!respuesta.ok) {

      setError(
        respuesta
          .datos
          ?.error
        ??
        "No se pudo actualizar la oferta."
      );

      return;
    }


    setAviso(
      nuevoEstado ===
        "Publicada"
        ? "Oferta publicada correctamente."
        : "Oferta despublicada correctamente."
    );


    await cargar();
  }


  // ====================================================
  // CERRAR OFERTA
  // ====================================================

  function cerrarOferta(
    oferta
  ) {

    /*
     * Abrimos el formulario para
     * seleccionar el motivo.
     */

    iniciarEdicion(
      oferta,
      "Cerrada"
    );
  }


  // ====================================================
  // POSTULACIONES POR OFERTA
  // ====================================================

  function postulacionesDe(
    ofertaId
  ) {

    return postulaciones
      .filter(
        (item) =>
          item.ofertaId ===
          ofertaId
      )
      .length;
  }


  // COLOR ESTADO

  function claseEstado(
    estado
  ) {

    if (
      estado ===
      "Publicada"
    ) {
      return "text-bg-success";
    }

    if (
      estado ===
      "Cerrada"
    ) {
      return "text-bg-secondary";
    }

    if (
      estado ===
      "Despublicada"
    ) {
      return "text-bg-danger";
    }

    return "text-bg-warning";
  }


  // UI

  return (

    <section
      className="admin-empleos"
      aria-labelledby="titulo-admin-ofertas"
    >

      <div className="admin-empleos__encabezado">

        <div>

          <h1
            className="h3 mb-1 ac-page-heading"
            id="titulo-admin-ofertas"
          >
            Ofertas de trabajo
          </h1>

          <p className="text-secondary mb-0 ac-redundant-copy">Crea, publica, despublica y cierra oportunidades laborales.</p>

        </div>


        <button
          type="button"
          className="btn btn-success"
          onClick={iniciarNueva}
        >
          Nueva oferta
        </button>

      </div>


      {aviso && (

        <p
          className="alert alert-success py-2"
          role="status"
        >
          {aviso}
        </p>
      )}


      {error && (

        <p
          className="alert alert-danger py-2"
          role="alert"
        >
          {error}
        </p>
      )}


      {mostrarFormulario && (

        <form
          className="card card-body caja caja--azul mb-3"
          onSubmit={guardar}
          noValidate
        >

          <h2 className="h5">

            {editando
              ? "Editar oferta"
              : "Crear oferta"}

          </h2>


          <div className="row g-3">

            {/* CARGO */}

            <div className="col-12 col-md-6">

              <label
                className="form-label"
                htmlFor="oferta-titulo"
              >
                Cargo
              </label>

              <select
                id="oferta-titulo"
                name="titulo"
                className={`form-select ${
                  erroresCampos.titulo
                    ? "is-invalid"
                    : ""
                }`}
                value={formulario.titulo}
                disabled={!formulario.area}
                onChange={cambiarCampo}
              >

                <option value="">
                  {formulario.area
                    ? "Selecciona un cargo"
                    : "Primero selecciona un área"}
                </option>

                {(
                  CARGOS_POR_AREA[
                    formulario.area
                  ] || []
                ).map((cargo) => (

                  <option
                    key={cargo.titulo}
                    value={cargo.titulo}
                  >
                    {cargo.titulo}
                  </option>

                ))}

              </select>

              {erroresCampos.titulo && (
                <div className="invalid-feedback">
                  {erroresCampos.titulo}
                </div>
              )}

            </div>


            {/* ÁREA */}

            <div className="col-12 col-md-6">

              <label
                className="form-label"
                htmlFor="oferta-area"
              >
                Área
              </label>

              <select
                id="oferta-area"
                name="area"
                className={`form-select ${
                  erroresCampos.area
                    ? "is-invalid"
                    : ""
                }`}
                value={formulario.area}
                onChange={cambiarCampo}
              >

                <option value="">
                  Selecciona un área
                </option>

                {AREAS.map((area) => (

                  <option
                    key={area}
                    value={area}
                  >
                    {area}
                  </option>

                ))}

              </select>

              {erroresCampos.area && (
                <div className="invalid-feedback">
                  {erroresCampos.area}
                </div>
              )}

            </div>


            {/* FAMILIA */}

            <div className="col-12 col-md-6">

              <label
                className="form-label"
                htmlFor="oferta-familia"
              >
                Familia del cargo
              </label>

              <input
                id="oferta-familia"
                name="familiaCargo"
                className={`form-control ${
                  erroresCampos.familiaCargo
                    ? "is-invalid"
                    : ""
                }`}
                value={formulario.familiaCargo}
                placeholder="Se completa automáticamente"
                readOnly
              />

              {erroresCampos.familiaCargo && (
                <div className="invalid-feedback">
                  {erroresCampos.familiaCargo}
                </div>
              )}

            </div>


            {/* UBICACIÓN */}

            <div className="col-12 col-md-6">

              <label
                className="form-label"
                htmlFor="oferta-ubicacion"
              >
                Ubicación
              </label>

              <input
                id="oferta-ubicacion"
                name="ubicacion"
                className={`form-control ${
                  erroresCampos.ubicacion
                    ? "is-invalid"
                    : ""
                }`}
                value={formulario.ubicacion}
                maxLength={160}
                onChange={cambiarCampo}
              />

              {erroresCampos.ubicacion && (
                <div className="invalid-feedback">
                  {erroresCampos.ubicacion}
                </div>
              )}

            </div>


            {/* MODALIDAD */}

            <div className="col-12 col-md-4">

              <label
                className="form-label"
                htmlFor="oferta-modalidad"
              >
                Modalidad
              </label>

              <select
                id="oferta-modalidad"
                name="modalidad"
                className="form-select"
                value={formulario.modalidad}
                onChange={cambiarCampo}
              >

                <option>
                  Presencial
                </option>

                <option>
                  Híbrida
                </option>

                <option>
                  Remota
                </option>

              </select>

            </div>


            {/* VACANTES */}

            <div className="col-12 col-md-4">

              <label
                className="form-label"
                htmlFor="oferta-cupos"
              >
                Vacantes
              </label>

              <input
                id="oferta-cupos"
                name="cupos"
                type="number"
                min="0"
                className={`form-control ${
                  erroresCampos.cupos
                    ? "is-invalid"
                    : ""
                }`}
                value={formulario.cupos}
                onChange={cambiarCampo}
              />

              {erroresCampos.cupos && (
                <div className="invalid-feedback">
                  {erroresCampos.cupos}
                </div>
              )}

            </div>


            {/* ESTADO */}

            <div className="col-12 col-md-4">

              <label
                className="form-label"
                htmlFor="oferta-estado"
              >
                Estado
              </label>

              <select
                id="oferta-estado"
                name="estado"
                className="form-select"
                value={formulario.estado}
                onChange={cambiarCampo}
              >

                <option>
                  Borrador
                </option>

                <option>
                  Publicada
                </option>

                <option>
                  Despublicada
                </option>

                <option>
                  Cerrada
                </option>

              </select>

            </div>


            {/* FECHA PUBLICACIÓN */}

            <div className="col-12 col-md-6">

              <label
                className="form-label"
                htmlFor="oferta-fecha-publicacion"
              >
                Fecha de publicación
              </label>

              <input
                id="oferta-fecha-publicacion"
                name="fechaPublicacion"
                type="date"
                className="form-control"
                value={formulario.fechaPublicacion}
                onChange={cambiarCampo}
              />

              <small className="text-secondary">
                Si se deja vacía, se asignará automáticamente al publicar.
              </small>

            </div>


            {/* FECHA CIERRE */}

            <div className="col-12 col-md-6">

              <label
                className="form-label"
                htmlFor="oferta-fecha-cierre"
              >
                Fecha de cierre
              </label>

              <input
                id="oferta-fecha-cierre"
                name="fechaCierre"
                type="date"
                className="form-control"
                value={formulario.fechaCierre}
                disabled={
                  formulario.estado !==
                  "Cerrada"
                }
                onChange={cambiarCampo}
              />

              <small className="text-secondary">
                Se asigna automáticamente al cerrar si se deja vacía.
              </small>

            </div>


            {/* DESCRIPCIÓN */}

            <div className="col-12">

              <label
                className="form-label"
                htmlFor="oferta-descripcion"
              >
                Descripción
              </label>

              <textarea
                id="oferta-descripcion"
                name="descripcion"
                className={`form-control ${
                  erroresCampos.descripcion
                    ? "is-invalid"
                    : ""
                }`}
                rows="4"
                value={formulario.descripcion}
                maxLength={5000}
                onChange={cambiarCampo}
              />

              {erroresCampos.descripcion && (
                <div className="invalid-feedback">
                  {erroresCampos.descripcion}
                </div>
              )}

            </div>


            {/* FUNCIONES */}

            <div className="col-12 col-lg-6">

              <label
                className="form-label"
                htmlFor="oferta-funciones"
              >
                Funciones principales
              </label>

              <textarea
                id="oferta-funciones"
                name="funcionesPrincipales"
                className={`form-control ${
                  erroresCampos.funcionesPrincipales
                    ? "is-invalid"
                    : ""
                }`}
                rows="4"
                value={formulario.funcionesPrincipales}
                maxLength={5000}
                onChange={cambiarCampo}
              />

              {erroresCampos.funcionesPrincipales && (
                <div className="invalid-feedback">
                  {erroresCampos.funcionesPrincipales}
                </div>
              )}

            </div>


            {/* REQUISITOS */}

            <div className="col-12 col-lg-6">

              <label
                className="form-label"
                htmlFor="oferta-requisitos"
              >
                Requisitos
              </label>

              <textarea
                id="oferta-requisitos"
                name="requisitos"
                className={`form-control ${
                  erroresCampos.requisitos
                    ? "is-invalid"
                    : ""
                }`}
                rows="4"
                value={formulario.requisitos}
                maxLength={5000}
                onChange={cambiarCampo}
              />

              {erroresCampos.requisitos && (
                <div className="invalid-feedback">
                  {erroresCampos.requisitos}
                </div>
              )}

            </div>


            {/* BENEFICIOS */}

            <div className="col-12 col-lg-6">

              <label
                className="form-label"
                htmlFor="oferta-beneficios"
              >
                Beneficios
              </label>

              <textarea
                id="oferta-beneficios"
                name="beneficios"
                className={`form-control ${
                  erroresCampos.beneficios
                    ? "is-invalid"
                    : ""
                }`}
                rows="3"
                value={formulario.beneficios}
                maxLength={5000}
                onChange={cambiarCampo}
              />

              {erroresCampos.beneficios && (
                <div className="invalid-feedback">
                  {erroresCampos.beneficios}
                </div>
              )}

            </div>


            {/* RANGO SALARIAL */}

            <div className="col-12 col-lg-6">

              <label
                className="form-label"
                htmlFor="oferta-sueldo"
              >
                Remuneración o rango salarial
              </label>

              <input
                id="oferta-sueldo"
                name="rangoSalarial"
                className={`form-control ${
                  erroresCampos.rangoSalarial
                    ? "is-invalid"
                    : ""
                }`}
                value={formulario.rangoSalarial}
                maxLength={200}
                placeholder="$1.300.000 - $1.600.000"
                onChange={cambiarCampo}
              />

              {erroresCampos.rangoSalarial && (
                <div className="invalid-feedback">
                  {erroresCampos.rangoSalarial}
                </div>
              )}

            </div>


            {/* MOTIVO CIERRE */}

            {formulario.estado ===
              "Cerrada" && (

              <div className="col-12">

                <label
                  className="form-label"
                  htmlFor="oferta-motivo-cierre"
                >
                  Motivo de cierre
                </label>

                <select
                  id="oferta-motivo-cierre"
                  name="motivoCierre"
                  className={`form-select ${
                    erroresCampos.motivoCierre
                      ? "is-invalid"
                      : ""
                  }`}
                  value={formulario.motivoCierre}
                  onChange={cambiarCampo}
                >

                  <option value="">
                    Selecciona un motivo
                  </option>

                  <option value="SIN_CUPOS">
                    Falta de cupos
                  </option>

                  <option value="DECISION_ADMINISTRATIVA">
                    Decisión administrativa
                  </option>

                </select>

                {erroresCampos.motivoCierre && (
                  <div className="invalid-feedback">
                    {erroresCampos.motivoCierre}
                  </div>
                )}

              </div>
            )}

          </div>


          <div className="d-flex justify-content-end gap-2 mt-3">

            <button
              type="button"
              className="btn btn-outline-secondary"
              onClick={() => {
                setMostrarFormulario(false);
                setErroresCampos({});
                setError("");
              }}
            >
              Cancelar
            </button>


            <button
              type="submit"
              className="btn btn-primary"
              disabled={guardando}
            >
              {guardando
                ? "Guardando..."
                : "Guardar oferta"}
            </button>

          </div>

        </form>
      )}


      {cargando ? (

        <p role="status">
          Cargando ofertas...
        </p>

      ) : (

        <div className="card card-body caja caja--azul">

          <div className="table-responsive ac-table-scroll ac-ofertas-table" tabIndex={0} aria-label="Tabla de ofertas laborales">

            <table className="table table-hover align-middle mb-0">

              <thead>

                <tr>
                  <th>Oferta</th>
                  <th>Ubicación</th>
                  <th>Modalidad</th>
                  <th>Vacantes</th>
                  <th>Estado</th>
                  <th>Postulaciones</th>
                  <th>Acciones</th>
                </tr>

              </thead>


              <tbody>

                {ofertas.map(
                  (oferta) => (

                    <tr key={oferta.id}>

                      <td>

                        <strong>
                          {oferta.titulo}
                        </strong>

                        <small className="d-block text-secondary">
                          {oferta.area}
                        </small>

                        <small className="d-block text-secondary">
                          {oferta.familiaCargo}
                        </small>

                      </td>


                      <td>
                        {oferta.ubicacion}
                      </td>


                      <td>
                        {oferta.modalidad}
                      </td>


                      <td>
                        {oferta.cupos ?? 0}
                      </td>


                      <td>

                        <span
                          className={`badge ${claseEstado(
                            oferta.estado
                          )}`}
                        >
                          {oferta.estado}
                        </span>

                        {oferta.estado ===
                          "Cerrada"
                          &&
                          oferta.motivoCierre
                          && (

                          <small className="d-block text-secondary mt-1">

                            {oferta.motivoCierre ===
                              "SIN_CUPOS"
                              ? "Falta de cupos"
                              : "Decisión administrativa"}

                          </small>
                        )}

                      </td>


                      <td>
                        {postulacionesDe(
                          oferta.id
                        )}
                      </td>


                      <td>

                        <div className="d-flex flex-wrap gap-2">

                          <button
                            type="button"
                            className="btn btn-sm btn-outline-primary"
                            onClick={() =>
                              iniciarEdicion(
                                oferta
                              )
                            }
                          >
                            Editar
                          </button>


                          {(
                            oferta.estado ===
                              "Borrador"
                            ||
                            oferta.estado ===
                              "Despublicada"
                          ) && (

                            <button
                              type="button"
                              className="btn btn-sm btn-success"
                              disabled={guardando}
                              onClick={() =>
                                cambiarEstado(
                                  oferta,
                                  "Publicada"
                                )
                              }
                            >
                              Publicar
                            </button>
                          )}


                          {oferta.estado ===
                            "Publicada" && (

                            <button
                              type="button"
                              className="btn btn-sm btn-outline-warning"
                              disabled={guardando}
                              onClick={() =>
                                cambiarEstado(
                                  oferta,
                                  "Despublicada"
                                )
                              }
                            >
                              Despublicar
                            </button>
                          )}


                          {oferta.estado !==
                            "Cerrada" && (

                            <button
                              type="button"
                              className="btn btn-sm btn-outline-danger"
                              disabled={guardando}
                              onClick={() =>
                                cerrarOferta(
                                  oferta
                                )
                              }
                            >
                              Cerrar
                            </button>
                          )}

                        </div>

                      </td>

                    </tr>
                  )
                )}


                {ofertas.length ===
                  0 && (

                  <tr>

                    <td
                      colSpan="7"
                      className="text-center text-secondary py-4"
                    >
                      Aún no hay ofertas.
                    </td>

                  </tr>
                )}

              </tbody>

            </table>

          </div>

        </div>
      )}

    </section>
  );
}


export default OfertasAdminPanel;