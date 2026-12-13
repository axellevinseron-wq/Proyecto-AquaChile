import { useEffect, useMemo, useState } from "react";
import { apiFetch } from "../apiClient";
import {validarCandidato,validarSolicitudEvaluacion,erroresDesdeApi,} from "../validacionesFormularios";

const ESTADOS = ["Pendiente", "En proceso", "Finalizada"];
const normalizar = (valor) => {
  const v = String(valor || "").toUpperCase();
  if (v.includes("FINAL") || v.includes("COMPLET")) return "Finalizada";
  if (v.includes("PROCES") || v.includes("EVALUACION")) return "En proceso";
  return "Pendiente";
};
const hoy = () => { const d = new Date(); return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, "0")}-${String(d.getDate()).padStart(2, "0")}`; };
const estadoApi = (v) => ({ Pendiente: "PENDIENTE", "En proceso": "EN_PROCESO", Finalizada: "FINALIZADA" })[v];

export default function GestionPostgreSQL({ vista, sesion }) {
  const [datos, setDatos] = useState({ postulantes: [], postulaciones: [], ofertas: [], solicitudes: [] });
  const [cargando, setCargando] = useState(true);
  const [error, setError] = useState("");
  const [aviso, setAviso] = useState("");
  const [busqueda, setBusqueda] = useState("");
  const [formCandidato, setFormCandidato] = useState(false);
  const [formSolicitud, setFormSolicitud] = useState(false);
  const [candidato, setCandidato] = useState({ nombre: "", correo: "", telefono: "", rut: "" });
  const [solicitud, setSolicitud] = useState({ postulacionId: "", evaluadorId: "", observaciones: "" });
  const [edicion, setEdicion] = useState(null);
  const [guardando, setGuardando] = useState(false);
  const [erroresCandidato,setErroresCandidato] = useState({});
  const [erroresSolicitud,setErroresSolicitud] = useState({});

  async function actualizar() {
    setCargando(true);
    setError("");
    try {
      const [postulantes, postulaciones, ofertas, solicitudes] = await Promise.all([
        apiFetch("/api/postulantes"), apiFetch("/api/postulaciones"),
        apiFetch("/api/ofertas"), sesion.rolApi === "ANALISTA_RECLUTAMIENTO" ? Promise.resolve([]) : apiFetch("/api/solicitudes"),
      ]);
      setDatos({ postulantes, postulaciones, ofertas, solicitudes });
    } catch (e) { setError(e.message || "No fue posible cargar PostgreSQL."); }
    finally { setCargando(false); }
  }
  useEffect(() => {
    let vigente = true;
    Promise.all([
      apiFetch("/api/postulantes"), apiFetch("/api/postulaciones"),
      apiFetch("/api/ofertas"), sesion.rolApi === "ANALISTA_RECLUTAMIENTO" ? Promise.resolve([]) : apiFetch("/api/solicitudes"),
    ]).then(([postulantes, postulaciones, ofertas, solicitudes]) => {
      if (vigente) setDatos({ postulantes, postulaciones, ofertas, solicitudes });
    }).catch((e) => {
      if (vigente) setError(e.message || "No fue posible cargar PostgreSQL.");
    }).finally(() => { if (vigente) setCargando(false); });
    return () => { vigente = false; };
  }, [sesion.rolApi]);

  const personas = useMemo(() => new Map(datos.postulantes.map(p => [p.id, p])), [datos.postulantes]);
  const ofertas = useMemo(() => new Map(datos.ofertas.map(o => [o.id, o])), [datos.ofertas]);
  const postulaciones = useMemo(() => datos.postulaciones.map(p => ({
    ...p, persona: personas.get(p.postulanteId), oferta: ofertas.get(p.ofertaId),
    solicitud: datos.solicitudes.find(s => s.postulacionId === p.id),
  })), [datos, personas, ofertas]);
  const filasCandidatos = useMemo(() => datos.postulantes.filter(p =>
    `${p.nombre} ${p.correo}`.toLowerCase().includes(busqueda.toLowerCase())
  ), [datos.postulantes, busqueda]);
  const filasSolicitudes = useMemo(() => datos.solicitudes.map(s => ({
    ...s, postulacion: postulaciones.find(p => p.id === s.postulacionId),
  })).filter(s => `${s.postulacion?.persona?.nombre || ""} ${s.postulacion?.oferta?.titulo || ""} ${s.estado}`.toLowerCase().includes(busqueda.toLowerCase())), [datos.solicitudes, postulaciones, busqueda]);

  async function ejecutar(accion, mensaje) {
    setGuardando(true); setError(""); setAviso("");
    try { await accion(); await actualizar(); setAviso(mensaje); return true; }
    catch (e) { setError(e.message || "No fue posible guardar."); return false; }
    finally { setGuardando(false); }
  }

  async function agregarCandidato(e) {
    e.preventDefault();

    const errores =
      validarCandidato(candidato);

    if (Object.keys(errores).length > 0) {
      setErroresCandidato(errores);

      setError(
        "Revisa los campos del candidato."
      );

      return;
    }

    if (
      datos.postulantes.some(
        (p) =>
          p.correo?.toLowerCase() ===
          candidato.correo
            .trim()
            .toLowerCase()
      )
    ) {
      setErroresCandidato({
        correo:
          "Ya existe un candidato con este correo.",
      });

      setError(
        "Ya existe un candidato con este correo."
      );

      return;
    }

    setGuardando(true);
    setError("");
    setAviso("");
    setErroresCandidato({});

    try {
      await apiFetch("/api/postulantes", {
        method: "POST",
        body: JSON.stringify(candidato),
      });

      await actualizar();

      setAviso(
        "Candidato registrado correctamente."
      );

      setFormCandidato(false);

      setCandidato({
        nombre: "",
        correo: "",
        telefono: "",
        rut: "",
      });

    } catch (e) {
      setErroresCandidato(
        erroresDesdeApi(e)
      );

      setError(
        e.message ||
        "No fue posible registrar el candidato."
      );

    } finally {
      setGuardando(false);
    }
  }

  async function agregarSolicitud(e) {
    e.preventDefault();

    const errores =
      validarSolicitudEvaluacion(
        solicitud
      );

    if (Object.keys(errores).length > 0) {
      setErroresSolicitud(errores);

      setError(
        "Revisa los datos de la solicitud."
      );

      return;
    }

    const body = {
      postulacionId:
        solicitud.postulacionId,

      evaluadorId:
        solicitud.evaluadorId || null,

      observaciones:
        solicitud.observaciones,

      estado: "PENDIENTE",

      fechaSolicitud: hoy(),

      fechaEvaluacion: null,
    };

    setGuardando(true);
    setError("");
    setAviso("");
    setErroresSolicitud({});

    try {
      await apiFetch(
        "/api/solicitudes",
        {
          method: "POST",
          body: JSON.stringify(body),
        }
      );

      await actualizar();

      setAviso(
        "Solicitud de evaluación creada correctamente."
      );

      setSolicitud({
        postulacionId: "",
        evaluadorId: "",
        observaciones: "",
      });

      setFormSolicitud(false);

    } catch (e) {
      setErroresSolicitud(
        erroresDesdeApi(e)
      );

      setError(
        e.message ||
        "No fue posible crear la solicitud."
      );

    } finally {
      setGuardando(false);
    }
  }


  async function cambiarEstado(s, estado) {
    const body = { postulacionId: s.postulacionId, evaluadorId: s.evaluadorId || null,
      observaciones: s.observaciones || "", estado: estadoApi(estado), fechaSolicitud: s.fechaSolicitud || hoy(),
      fechaEvaluacion: estado === "Finalizada" ? hoy() : s.fechaEvaluacion || null };
    await ejecutar(() => apiFetch(`/api/solicitudes/${s.id}`, { method: "PUT", body: JSON.stringify(body) }), "Estado actualizado en PostgreSQL.");
  }

  async function guardarObservaciones(s) {
    const body = { postulacionId: s.postulacionId, evaluadorId: s.evaluadorId || null,
      estado: s.estado, observaciones: edicion.texto, fechaSolicitud: s.fechaSolicitud || hoy(),
      fechaEvaluacion: s.fechaEvaluacion || null };
    if (await ejecutar(() => apiFetch(`/api/solicitudes/${s.id}`, { method: "PUT", body: JSON.stringify(body) }), "Observaciones guardadas en PostgreSQL.")) setEdicion(null);
  }

  const campo = (
    label,
    name,
    valor,
    setter,
    errores,
    type = "text",
    placeholder = ""
  ) => (
    <label
      className="form-label d-block"
      key={name}
    >
      {label}

      <input
        type={type}
        placeholder={placeholder}
        className={`form-control ${
          errores[name] ? "is-invalid" : ""
        }`}
        value={valor[name]}
        onChange={(e) => {
          setter((prev) => ({
            ...prev,
            [name]: e.target.value,
          }));

          if (setter === setCandidato) {
            setErroresCandidato(
              (actual) => ({
                ...actual,
                [name]: "",
              })
            );

            setError("");
          }
        }}
      />

      {errores[name] && (
        <div className="invalid-feedback d-block">
          {errores[name]}
        </div>
      )}
    </label>
  );


  return <section>
    <div className="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-3">
      <h1 className="h3 mb-0">{vista === "candidatos" ? "Candidatos" : "Solicitudes de evaluación"}</h1>
      <button className="btn btn-outline-primary btn-sm" onClick={actualizar}>Actualizar desde PostgreSQL</button>
    </div>
    {error && <div role="alert" className="alert alert-danger">{error}</div>}
    {aviso && <div role="status" className="alert alert-success">{aviso}</div>}
    {cargando && <p role="status">Cargando registros reales…</p>}
    {!cargando && <>
      <div className="card card-body caja caja--azul mb-3">
        <div className="d-flex flex-wrap justify-content-between gap-2 mb-3">
          <input aria-label="Buscar registros" className="form-control" style={{ maxWidth: 390 }} placeholder="Buscar por nombre, correo, oferta o estado" value={busqueda} onChange={e => setBusqueda(e.target.value)} />
          {vista === "candidatos" ? <button
            type="button"
            className="btn btn-success"
            onClick={() => {
              setFormCandidato((actual) => !actual);

              setErroresCandidato({});
              setError("");
              setAviso("");
            }}
          >
            + Agregar candidato
          </button>
            : <button
              type="button"
              className="btn btn-success"
              onClick={() => {
                setFormSolicitud((actual) => !actual);

                setErroresSolicitud({});
                setError("");
                setAviso("");
              }}
            >
              + Nueva solicitud
            </button>}
            
        </div>
        {vista === "candidatos" && formCandidato && <form onSubmit={agregarCandidato} className="border rounded p-3 mb-3" noValidate>
          <h2 className="h5">Registrar postulante en PostgreSQL</h2>
          {campo("Nombre completo", "nombre", candidato,setCandidato,erroresCandidato)}
          {campo("Correo", "correo", candidato,setCandidato,erroresCandidato,"email","nombre@correo.cl")}
          {campo("Teléfono", "telefono", candidato, setCandidato,erroresCandidato,"tel","+56 9 1234 5678")}
          {campo("RUT", "rut", candidato, setCandidato,erroresCandidato,"text","12.345.678-5")}
          <button className="btn btn-primary" disabled={guardando}>Guardar candidato</button>
        </form>}
        {vista === "solicitudes" && formSolicitud && <form onSubmit={agregarSolicitud} className="border rounded p-3 mb-3" noValidate>
          <h2 className="h5">Crear solicitud de evaluación</h2>
          <label className="form-label d-block">Postulación
            <select
              className={`form-select ${
                erroresSolicitud.postulacionId
                  ? "is-invalid"
                  : ""
              }`}
              value={solicitud.postulacionId}
              onChange={(e) => {
                setSolicitud((s) => ({
                  ...s,
                  postulacionId:
                    e.target.value,
                }));

                setErroresSolicitud(
                  (actual) => ({
                    ...actual,
                    postulacionId: "",
                  })
                );

                setError("");
              }}
            >
              <option value="">
                Seleccionar postulación
              </option>

              {postulaciones
                .filter((p) => !p.solicitud)
                .map((p) => (
                  <option
                    key={p.id}
                    value={p.id}
                  >
                    {p.persona?.nombre ||
                      "Postulante"}
                    {" — "}
                    {p.oferta?.titulo ||
                      "Oferta"}
                  </option>
                ))}
            </select>

            {erroresSolicitud.postulacionId && (
              <div className="invalid-feedback d-block">
                {
                  erroresSolicitud
                    .postulacionId
                }
              </div>
            )}

          </label>
          <label className="form-label d-block">Observaciones
            <textarea
              className={`form-control ${
                erroresSolicitud.observaciones
                  ? "is-invalid"
                  : ""
              }`}
              value={solicitud.observaciones}
              maxLength={2000}
              onChange={(e) => {
                setSolicitud((s) => ({
                  ...s,
                  observaciones:
                    e.target.value,
                }));

                setErroresSolicitud(
                  (actual) => ({
                    ...actual,
                    observaciones: "",
                  })
                );
                setError("");
              }}
            />

            <small className="text-secondary">
              {solicitud.observaciones.length}/2000
            </small>

            {erroresSolicitud.observaciones && (
              <div className="invalid-feedback d-block">
                {
                  erroresSolicitud
                    .observaciones
                }
              </div>
            )}
          </label>
          
          <p className="small text-secondary">El evaluador se podrá asignar posteriormente. Se registra con estado Pendiente.</p>
          <button className="btn btn-primary" disabled={guardando}>Guardar solicitud</button>
        </form>}
        {vista === "candidatos" ? <>
          <p className="text-secondary small">{datos.postulantes.length} postulantes registrados en PostgreSQL.</p>
          <div className="table-responsive"><table className="table table-hover align-middle"><thead><tr><th>Nombre</th><th>Correo</th><th>RUT</th><th>Postulaciones</th></tr></thead><tbody>
            {filasCandidatos.map(p => <tr key={p.id}><td>{p.nombre}</td><td>{p.correo}</td><td>{p.rut || "—"}</td><td>{postulaciones.filter(x => x.postulanteId === p.id).length}</td></tr>)}
          </tbody></table></div>
        </> : <>
          <p className="text-secondary small">{datos.solicitudes.length} solicitudes de evaluación y {postulaciones.length} postulaciones reales. Las postulaciones sin solicitud aún pueden evaluarse con IA.</p>
          <div className="table-responsive"><table className="table table-hover align-middle"><thead><tr><th>Postulante</th><th>Oferta</th><th>Estado</th><th>Fecha</th><th>Actualizar estado</th><th>Observaciones</th></tr></thead><tbody>
            {filasSolicitudes.map(s => <tr key={s.id}><td>{s.postulacion?.persona?.nombre || "Postulante"}</td><td>{s.postulacion?.oferta?.titulo || "Oferta"}</td><td>{normalizar(s.estado)}</td><td>{s.fechaSolicitud || "—"}</td><td><select aria-label={`Estado de ${s.postulacion?.persona?.nombre || s.id}`} className="form-select form-select-sm" disabled={guardando} value={normalizar(s.estado)} onChange={e => cambiarEstado(s, e.target.value)}>{ESTADOS.map(v => <option key={v}>{v}</option>)}</select></td><td style={{minWidth: 250}}>{edicion?.id === s.id ? <>
              <textarea aria-label="Editar observaciones" className="form-control" maxLength={2000} value={edicion.texto} disabled={guardando} onChange={e => setEdicion({id:s.id,texto:e.target.value})}/>
              <small>{edicion.texto.length}/2000</small>
              <div className="d-flex gap-2 mt-2"><button type="button" className="btn btn-primary btn-sm" disabled={guardando} onClick={() => guardarObservaciones(s)}>Guardar</button><button type="button" className="btn btn-outline-secondary btn-sm" disabled={guardando} onClick={() => setEdicion(null)}>Cancelar</button></div>
            </> : <><div style={{whiteSpace:"pre-wrap",overflowWrap:"anywhere"}}>{s.observaciones || "Sin observaciones"}</div><button type="button" className="btn btn-outline-primary btn-sm mt-1" disabled={guardando} onClick={() => setEdicion({id:s.id,texto:s.observaciones || ""})}>Editar observaciones</button></>}</td></tr>)}
          </tbody></table></div>
          {filasSolicitudes.length === 0 && <p>No hay solicitudes de evaluación registradas. Puedes crear una a partir de una postulación.</p>}
        </>}
      </div>
    </>}
  </section>;
}
