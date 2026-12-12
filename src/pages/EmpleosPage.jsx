import { useEffect, useMemo, useRef, useState } from "react";
import { Link, useParams } from "react-router-dom";
import { apiFetch } from "../apiClient";
import {validarPostulacion,erroresDesdeApi,} from "../validacionesFormularios";

const adaptar = o => ({...o, area: o.categoria || "General", ubicacion: o.ubicacion || "No informada", modalidad: o.modalidad || "No informada", jornada: "", fechaCierre: ""});
async function pedir(metodo, ruta, cuerpo) {
  try {
    const datos = await apiFetch(`/api/publico${ruta}`, {method: metodo, body: cuerpo});
    return {ok:true, datos: Array.isArray(datos) ? {items:datos.map(adaptar)} : metodo === "GET" ? {oferta:adaptar(datos)} : datos};
  } catch (e) { 
    return {
      ok:false, 
      datos:{
        error:e.message,
        erroresCampos:erroresDesdeApi(e),
      },
    }; 
  }
}

import Icon from "../components/Icon";
import logoAquachile from "../assets/logo-aquachile.png";

function claseArea(area) {
  const nombre = area.trim().toLocaleLowerCase("es-CL");
  if (nombre.includes("oper")) return "empleos__chip--operaciones";
  if (nombre.includes("mant")) return "empleos__chip--mantencion";
  if (nombre.includes("person")) return "empleos__chip--personas";
  return "empleos__chip--default";
}

function EmpleosPage() {
  const { ofertaId } = useParams();
  const [ofertas, setOfertas] = useState([]);
  const [oferta, setOferta] = useState(null);
  const [estadoCarga, setEstadoCarga] = useState("cargando");
  const [busqueda, setBusqueda] = useState("");
  const [filtroFamilia, setFiltroFamilia] = useState("");
  const [filtroModalidad, setFiltroModalidad] = useState("");
  const [filtroUbicacion, setFiltroUbicacion] = useState("");
  const [formulario, setFormulario] = useState({ nombre: "", correo: "", telefono: "", rut: "" });
  const [archivoCv, setArchivoCv] = useState(null);
  const entradaCv = useRef(null);
  const [enviando, setEnviando] = useState(false);
  const [mensaje, setMensaje] = useState("");
  const [error, setError] = useState("");
  const [erroresCampos, setErroresCampos] =useState({});

  useEffect(() => {
    const tituloAnterior = document.title;
    document.title = oferta ? `${oferta.titulo} | AquaChile Empleos` : "AquaChile Empleos";
    return () => {
      document.title = tituloAnterior;
    };
  }, [oferta, ofertaId]);

  useEffect(() => {
    let activo = true;
    const ruta = ofertaId ? `/ofertas/${ofertaId}` : "/ofertas";
    pedir("GET", ruta).then((respuesta) => {
      if (!activo) return;
      if (!respuesta.ok) {
        setError(respuesta.datos?.error ?? "No se pudieron cargar las ofertas.");
        setEstadoCarga("error");
        return;
      }
      if (ofertaId) {
        setOferta(respuesta.datos.oferta);
      } else {
        setOfertas(respuesta.datos.items);
      }
      setEstadoCarga("listo");
    });
    return () => {
      activo = false;
    };
  }, [ofertaId]);

  const familiasDisponibles = useMemo(() => {

    return [
      ...new Set(
        ofertas
          .map((item) => item.familiaCargo)
          .filter(
            (valor) =>
              valor &&
              valor !== "No informada"
          )
      ),
    ].sort((a, b) =>
      a.localeCompare(
        b,
        "es"
      )
    );

  }, [ofertas]);


  const modalidadesDisponibles = useMemo(() => {

    return [
      ...new Set(
        ofertas
          .map((item) => item.modalidad)
          .filter(Boolean)
      ),
    ].sort((a, b) =>
      a.localeCompare(
        b,
        "es"
      )
    );

  }, [ofertas]);


  const ubicacionesDisponibles = useMemo(() => {

    return [
      ...new Set(
        ofertas
          .map((item) => item.ubicacion)
          .filter(Boolean)
      ),
    ].sort((a, b) =>
      a.localeCompare(
        b,
        "es"
      )
    );

  }, [ofertas]);


  const ofertasFiltradas = useMemo(() => {

    const texto =
      busqueda
        .trim()
        .toLocaleLowerCase("es-CL");


    return ofertas.filter((item) => {

      // ======================================
      // BUSCADOR
      // ======================================

      const coincideBusqueda =
        !texto ||
        [
          item.titulo,
          item.area,
          item.familiaCargo,
          item.ubicacion,
          item.modalidad,
          item.descripcion,
          item.funcionesPrincipales,
          item.requisitos,
        ]
          .filter(Boolean)
          .some((valor) =>
            String(valor)
              .toLocaleLowerCase(
                "es-CL"
              )
              .includes(texto)
          );


      // ======================================
      // FAMILIA
      // ======================================

      const coincideFamilia =
        !filtroFamilia ||
        item.familiaCargo ===
          filtroFamilia;


      // ======================================
      // MODALIDAD
      // ======================================

      const coincideModalidad =
        !filtroModalidad ||
        item.modalidad ===
          filtroModalidad;


      // ======================================
      // UBICACIÓN
      // ======================================

      const coincideUbicacion =
        !filtroUbicacion ||
        item.ubicacion ===
          filtroUbicacion;


      return (
        coincideBusqueda &&
        coincideFamilia &&
        coincideModalidad &&
        coincideUbicacion
      );
    });

  }, [
    ofertas,
    busqueda,
    filtroFamilia,
    filtroModalidad,
    filtroUbicacion,
  ]);

  function cambiarCampo(evento) {
    const { name, value } = evento.target;
    setFormulario((actual) => ({ ...actual, [name]: value }));
    setErroresCampos((actual)=>({ ...actual,[name]: "",}));
    setError("");
    setMensaje("");
  }

  function cambiarArchivoCv(evento) {
  const archivo =
    evento.target.files?.[0] ?? null;

  setArchivoCv(archivo);

  setErroresCampos((actual) => ({
    ...actual,
    cv: "",
  }));

  setError("");
}

  async function postular(evento) {
    evento.preventDefault();

    const errores = validarPostulacion(
      formulario,
      archivoCv
    );

    if (Object.keys(errores).length > 0) {
      setErroresCampos(errores);

      setError(
        "Revisa los datos de tu postulación."
      );

      return;
    }

    setEnviando(true);
    setError("");
    setMensaje("");
    setErroresCampos({});

    const datosPostulacion = {
      ofertaId: oferta.id,
      ...formulario,
    };

    const cuerpo = new FormData();

    for (
      const [nombre, valor]
      of Object.entries(datosPostulacion)
    ) {
      cuerpo.append(nombre, valor);
    }

    cuerpo.append("cv", archivoCv);

    const respuesta = await pedir(
      "POST",
      "/postulaciones",
      cuerpo
    );

    setEnviando(false);

    if (!respuesta.ok) {
      setErroresCampos(
        respuesta.datos?.erroresCampos || {}
      );

      setError(
        respuesta.datos?.error ||
        "No se pudo enviar tu postulación."
      );

      return;
    }

    setMensaje(
      "Postulación enviada correctamente. Recibimos tus antecedentes."
    );

    setFormulario({
      nombre: "",
      correo: "",
      telefono: "",
      rut: "",
    });

    setArchivoCv(null);
    setErroresCampos({});

    if (entradaCv.current) {
      entradaCv.current.value = "";
    }
  }

  return (
    <div className="empleos">
      <header className="empleos__barra">
        <Link className="empleos__marca" to="/empleos" aria-label="AquaChile Empleos">
          <img className="empleos__logo" src={logoAquachile} alt="" />
          <span className="empleos__marca-texto">AquaChile <strong>Empleos</strong></span>
        </Link>
        <Link className="empleos__acceso" to="/acceso">Acceso equipo</Link>
      </header>

      <main className="empleos__contenido">
        {!ofertaId ? (
          <>
            <section className="empleos__hero">
              <span className="empleos__eyebrow">PERSONAS QUE HACEN LA DIFERENCIA</span>
              <h1>Encuentra tu próximo desafío</h1>
              <p>Revisa las oportunidades disponibles y postula para ser parte de nuestro equipo.</p>
              <label className="empleos__busqueda">
                <span className="visually-hidden">Buscar ofertas</span>
                <span className="empleos__busqueda-icono" aria-hidden="true">
                  <Icon nombre="search" size={21} />
                </span>
                <input
                  type="search"
                  placeholder="Cargo, área o ubicación"
                  value={busqueda}
                  onChange={(evento) => setBusqueda(evento.target.value)}
                />
              </label>
              <div className="empleos__filtros">

                {/* ==================================
                    FAMILIA DEL CARGO
                ================================== */}

                <div className="empleos__filtro">

                  <label htmlFor="empleos-familia">
                    Familia del cargo
                  </label>

                  <select
                    id="empleos-familia"
                    className="form-select"
                    value={filtroFamilia}
                    onChange={(evento) =>
                      setFiltroFamilia(
                        evento.target.value
                      )
                    }
                  >

                    <option value="">
                      Todas las familias
                    </option>

                    {familiasDisponibles.map(
                      (familia) => (

                        <option
                          key={familia}
                          value={familia}
                        >
                          {familia}
                        </option>

                      )
                    )}

                  </select>

                </div>


                {/* ==================================
                    MODALIDAD
                ================================== */}

                <div className="empleos__filtro">

                  <label htmlFor="empleos-modalidad">
                    Modalidad
                  </label>

                  <select
                    id="empleos-modalidad"
                    className="form-select"
                    value={filtroModalidad}
                    onChange={(evento) =>
                      setFiltroModalidad(
                        evento.target.value
                      )
                    }
                  >

                    <option value="">
                      Todas las modalidades
                    </option>

                    {modalidadesDisponibles.map(
                      (modalidad) => (

                        <option
                          key={modalidad}
                          value={modalidad}
                        >
                          {modalidad}
                        </option>

                      )
                    )}

                  </select>

                </div>


                {/* ==================================
                    UBICACIÓN
                ================================== */}

                <div className="empleos__filtro">

                  <label htmlFor="empleos-ubicacion">
                    Ubicación
                  </label>

                  <select
                    id="empleos-ubicacion"
                    className="form-select"
                    value={filtroUbicacion}
                    onChange={(evento) =>
                      setFiltroUbicacion(
                        evento.target.value
                      )
                    }
                  >

                    <option value="">
                      Todas las ubicaciones
                    </option>

                    {ubicacionesDisponibles.map(
                      (ubicacion) => (

                        <option
                          key={ubicacion}
                          value={ubicacion}
                        >
                          {ubicacion}
                        </option>

                      )
                    )}

                  </select>

                </div>
                {(
                  busqueda ||
                  filtroFamilia ||
                  filtroModalidad ||
                  filtroUbicacion
                ) && (

                  <div className="empleos__limpiar-filtros">

                    <button
                      type="button"
                      className="btn btn-light btn-sm"
                      onClick={() => {

                        setBusqueda("");

                        setFiltroFamilia("");

                        setFiltroModalidad("");

                        setFiltroUbicacion("");
                      }}
                    >
                      Limpiar filtros
                    </button>

                  </div>
                )}

              </div>
            </section>

            <section className="empleos__resultados" aria-labelledby="titulo-ofertas">
              <div className="empleos__encabezado-lista">
                <div>
                  <h2 id="titulo-ofertas">Oportunidades laborales</h2>
                  <p>Explora las vacantes que tenemos disponibles.</p>
                </div>
                {estadoCarga === "listo" && (
                  <span className="empleos__contador">{ofertasFiltradas.length} ofertas</span>
                )}
              </div>

              {estadoCarga === "cargando" && <p role="status">Cargando ofertas...</p>}
              {estadoCarga === "error" && <p className="empleos__error" role="alert">{error}</p>}
              {estadoCarga === "listo" && ofertasFiltradas.length === 0 && (
                <div className="empleos__vacio">
                  <h3>No encontramos ofertas</h3>
                  <p>Prueba con otro término o vuelve más adelante para ver nuevas oportunidades.</p>
                </div>
              )}
              {estadoCarga === "listo" && ofertasFiltradas.length > 0 && (
                <div className="empleos__rejilla">
                  {ofertasFiltradas.map((item) => (
                    <article className="empleos__tarjeta" key={item.id}>
                      <div className="empleos__tarjeta-top">
                        <span className="empleos__icono" aria-hidden="true">↗</span>
                        <div className="empleos__etiquetas-superiores">
                          <span className={`empleos__chip ${claseArea(item.area)}`}>{item.area}</span>
                        </div>
                      </div>
                      <h3>{item.titulo}</h3>
                      <p className="empleos__ubicacion">{item.ubicacion}</p>
                      <div className="empleos__etiquetas">
                        <span className={`empleos__chip empleos__chip--dato empleos__chip--${item.modalidad.toLocaleLowerCase("es-CL")}`}>
                          {item.modalidad}
                        </span>

                        <span className="empleos__chip empleos__chip--dato">
                          {item.cupos}{" "}
                          {item.cupos === 1
                            ? "vacante"
                            : "vacantes"}
                        </span>

                      </div>
                      <Link className="empleos__ver" to={`/empleos/${item.id}`}>
                        <span>Ver oferta</span>
                        <span className="empleos__ver-flecha" aria-hidden="true">→</span>
                      </Link>
                    </article>
                  ))}
                </div>
              )}
            </section>
          </>
        ) : (
          <section className="empleos__detalle">
            <Link to="/empleos" className="empleos__volver">← Volver a las ofertas</Link>
            {estadoCarga === "cargando" && <p role="status">Cargando oferta...</p>}
            {estadoCarga === "error" && <p className="empleos__error" role="alert">{error}</p>}
            {estadoCarga === "listo" && oferta && (
              <>
                <div className="empleos__detalle-cabecera">
                  <div className="empleos__etiquetas-superiores">
                    <span className={`empleos__chip empleos__chip--detalle ${claseArea(oferta.area)}`}>{oferta.area}</span>
                  </div>
                  <h1>{oferta.titulo}</h1>
                  <p>{oferta.ubicacion}</p>
                  <div className="empleos__detalle-meta" aria-label="Condiciones del cargo">
                    <span className="empleos__chip empleos__chip--detalle-dato">{oferta.modalidad}</span>
                    <span className="empleos__chip empleos__chip--detalle-dato">
                      {oferta.cupos}{" "}
                      {oferta.cupos === 1
                        ? "vacante"
                        : "vacantes"}
                    </span>
                  </div>
                </div>
                <div className="empleos__detalle-grid">
                  <article className="empleos__descripcion">

                    {/* DESCRIPCIÓN */}

                    <h2>
                      Sobre el cargo
                    </h2>

                    <p>
                      {oferta.descripcion}
                    </p>


                    {/* INFORMACIÓN GENERAL */}

                    <h2 className="mt-4">
                      Información de la oferta
                    </h2>

                    <div className="row g-3 mb-4">

                      <div className="col-12 col-md-6">

                        <strong>
                          Familia del cargo
                        </strong>

                        <p className="mb-0">
                          {oferta.familiaCargo ||
                            "No informada"}
                        </p>

                      </div>


                      <div className="col-12 col-md-6">

                        <strong>
                          Ubicación
                        </strong>

                        <p className="mb-0">
                          {oferta.ubicacion}
                        </p>

                      </div>


                      <div className="col-12 col-md-6">

                        <strong>
                          Modalidad
                        </strong>

                        <p className="mb-0">
                          {oferta.modalidad}
                        </p>

                      </div>


                      <div className="col-12 col-md-6">

                        <strong>
                          Vacantes disponibles
                        </strong>

                        <p className="mb-0">

                          {oferta.cupos}{" "}

                          {oferta.cupos === 1
                            ? "vacante"
                            : "vacantes"}

                        </p>

                      </div>


                      <div className="col-12 col-md-6">

                        <strong>
                          Fecha de publicación
                        </strong>

                        <p className="mb-0">

                          {oferta.fechaPublicacion ||
                            "No informada"}

                        </p>

                      </div>


                      {oferta.fechaCierre && (

                        <div className="col-12 col-md-6">

                          <strong>
                            Fecha de cierre
                          </strong>

                          <p className="mb-0">
                            {oferta.fechaCierre}
                          </p>

                        </div>
                      )}

                    </div>


                    {/* FUNCIONES */}

                    {oferta.funcionesPrincipales && (

                      <>
                        <h2>
                          Funciones principales
                        </h2>

                        <p>
                          {oferta.funcionesPrincipales}
                        </p>
                      </>
                    )}


                    {/* REQUISITOS */}

                    {oferta.requisitos && (

                      <>
                        <h2>
                          Requisitos
                        </h2>

                        <p>
                          {oferta.requisitos}
                        </p>
                      </>
                    )}


                    {/* BENEFICIOS */}

                    {oferta.beneficios && (

                      <>
                        <h2>
                          Beneficios
                        </h2>

                        <p>
                          {oferta.beneficios}
                        </p>
                      </>
                    )}


                    {/* REMUNERACIÓN */}

                    <h2>
                      Remuneración
                    </h2>

                    <p>
                      {oferta.rangoSalarial ||
                        "Remuneración a convenir"}
                    </p>


                    {/* CIERRE */}

                    {oferta.fechaCierre && (

                      <p className="empleos__cierre">

                        Postulaciones hasta el{" "}
                        {oferta.fechaCierre}

                      </p>
                    )}

                  </article>
                  <form className="empleos__formulario" onSubmit={postular}>
                    <h2>Postula a esta oferta</h2>
                    <p>Déjanos tus datos y el equipo de selección se pondrá en contacto contigo.</p>
                    {mensaje && (
                      <div className="empleos__exito" role="status">
                        <Icon nombre="check" size={18} />
                        <span>{mensaje}</span>
                      </div>
                    )}
                    <label>
                      Nombre completo
                      <input
                        name="nombre"
                        value={formulario.nombre}
                        onChange={cambiarCampo}
                        maxLength={120}
                        className={
                          erroresCampos.nombre
                            ? "is-invalid"
                            : ""
                        }
                      />

                      {erroresCampos.nombre && (
                        <span className="invalid-feedback d-block">
                          {erroresCampos.nombre}
                        </span>
                      )}
                    </label>

                    <label>
                      Correo electrónico
                      <input
                        name="correo"
                        type="email"
                        autoComplete="email"
                        value={formulario.correo}
                        onChange={cambiarCampo}
                        maxLength={200}
                        className={
                          erroresCampos.correo
                            ? "is-invalid"
                            : ""
                        }
                      />

                      {erroresCampos.correo && (
                        <span className="invalid-feedback d-block">
                          {erroresCampos.correo}
                        </span>
                      )}
                    </label>

                    <label>
                      Teléfono
                      <input
                        name="telefono"
                        type="tel"
                        autoComplete="tel"
                        value={formulario.telefono}
                        onChange={cambiarCampo}
                        maxLength={40}
                        className={
                          erroresCampos.telefono
                            ? "is-invalid"
                            : ""
                        }
                      />

                      {erroresCampos.telefono && (
                        <span className="invalid-feedback d-block">
                          {erroresCampos.telefono}
                        </span>
                      )}
                    </label>

                    <label>
                      RUT <span>(opcional)</span>
                      <input
                        name="rut"
                        value={formulario.rut}
                        onChange={cambiarCampo}
                        maxLength={20}
                        className={
                          erroresCampos.rut
                            ? "is-invalid"
                            : ""
                        }
                      />

                      {erroresCampos.rut && (
                        <span className="invalid-feedback d-block">
                          {erroresCampos.rut}
                        </span>
                      )}
                    </label>

                    <label htmlFor="postulacion-cv">Currículum vitae (PDF, máximo 5 MB)</label>
                    <input
                      ref={entradaCv}
                      id="postulacion-cv"
                      type="file"
                      accept=".pdf,application/pdf"
                      required
                      onChange={cambiarArchivoCv}
                      aria-describedby="postulacion-cv-ayuda"
                    />
                    {erroresCampos.cv && (
                    <span className="invalid-feedback d-block">
                      {erroresCampos.cv}
                    </span>
                    )}
                    
                    <small id="postulacion-cv-ayuda">
                      {archivoCv ? `Archivo seleccionado: ${archivoCv.name}` : "Adjuntar el CV es obligatorio."}
                    </small>
                    {error && <p className="empleos__error" role="alert">{error}</p>}
                    <button type="submit" disabled={enviando}>
                      {enviando ? "Enviando..." : "Enviar postulación"}
                    </button>
                    <small>Al postular, autorizas al equipo de selección a contactarte sobre esta oportunidad. El CV se conservará junto a tu postulación hasta que un administrador lo elimine.</small>
                  </form>
                </div>
              </>
            )}
          </section>
        )}
      </main>

      <footer className="empleos__pie">
        <span>AquaChile Empleos</span>
        <span>Oportunidades para crecer y aportar.</span>
      </footer>
    </div>
  );
}

export default EmpleosPage;
