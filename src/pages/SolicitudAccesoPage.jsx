import { useState } from "react";
import { Link, useSearchParams } from "react-router-dom";
import { FechaHora } from "../components/Reloj";
import {validarSolicitudAcceso,validarConsultaAcceso,erroresDesdeApi,} from "../validacionesFormularios";
import { crearSolicitudAccesoApi, consultarSolicitudAccesoApi } from "../solicitudesAccesoApi";
import "./SolicitudAccesoPage.css";

const INICIAL = { nombre: "", apellido: "", rut: "", telefono: "", correo: "", usuario: "", motivo: "" };

function formatearRut(valor) {
  const limpio = String(valor || "").replace(/[^\dkK]/g, "").toUpperCase().slice(0, 9);
  if (limpio.length < 2) return limpio;
  const cuerpo = limpio.slice(0, -1).replace(/\B(?=(\d{3})+(?!\d))/g, ".");
  return `${cuerpo}-${limpio.slice(-1)}`;
}

function formatearFecha(fecha) {
  if (!fecha) return "";
  const valor = new Date(fecha);
  return Number.isNaN(valor.getTime()) ? "" : valor.toLocaleString("es-CL", { dateStyle: "medium", timeStyle: "short" });
}

function etiquetaEstado(estado) {
  return { PENDIENTE: "Pendiente", ACEPTADA: "Aceptada", RECHAZADA: "Rechazada" }[estado] || estado;
}

function Formulario({ alCrear }) {
  const [datos, setDatos] = useState(INICIAL);
  const [error, setError] = useState("");
  const [erroresCampos,setErroresCampos] = useState({});
  const [cv, setCv] = useState(null);
  const [cargando, setCargando] = useState(false);
  const cambiar = (e) => {
    const { name, value } =
      e.target;

    setDatos((actual) => ({
      ...actual,

      [name]:
        name === "rut"
          ? formatearRut(value)
          : value,
    }));

    setErroresCampos((actual) => ({
      ...actual,
      [name]: "",
    }));

    setError("");
  };

  async function enviar(e) {
    e.preventDefault();

    const errores =
      validarSolicitudAcceso(
        datos,
        cv
      );

    if (Object.keys(errores).length > 0) {
      setErroresCampos(errores);

      setError(
        "Revisa los campos marcados antes de enviar la solicitud."
      );

      return;
    }

    setCargando(true);
    setError("");
    setErroresCampos({});

    try {
      const resultado =
        await crearSolicitudAccesoApi(
          datos,
          cv
        );

      if (!resultado.codigoSeguimiento) {
        throw new Error(
          "El servidor no devolvió un código de seguimiento."
        );
      }

      alCrear({
        correo:
          datos.correo.trim(),

        codigo:
          resultado.codigoSeguimiento,
      });

      setDatos(INICIAL);
      setCv(null);

    } catch (err) {

      const erroresBackend =
        erroresDesdeApi(
          err,
          {
            usuarioSolicitado:
              "usuario",
          }
        );

      setErroresCampos(
        erroresBackend
      );

      setError(
        err.message ||
        "No se pudo registrar la solicitud."
      );

    } finally {
      setCargando(false);
    }
  }

  return (
    <form onSubmit={enviar}className="sa-form"noValidate>
      <div className="sa-form-grid">
        <label>Nombre <input
          name="nombre"
          autoComplete="given-name"
          value={datos.nombre}
          onChange={cambiar}
          maxLength={100}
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

        <label>Apellido <input
          name="apellido"
          autoComplete="family-name"
          value={datos.apellido}
          onChange={cambiar}
          maxLength={100}
          className={
            erroresCampos.apellido
              ? "is-invalid"
              : ""
          }
        />

        {erroresCampos.apellido && (
          <span className="invalid-feedback d-block">
            {erroresCampos.apellido}
          </span>
        )}
        </label>

        <label>RUT <input
          name="rut"
          placeholder="12.345.678-5"
          value={datos.rut}
          onChange={cambiar}
          maxLength={12}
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
        
        <label>Teléfono <input
          name="telefono"
          type="tel"
          autoComplete="tel"
          placeholder="+56 9 1234 5678"
          value={datos.telefono}
          onChange={cambiar}
          maxLength={18}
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

        <label>Correo electrónico <input
          name="correo"
          type="email"
          autoComplete="email"
          placeholder="nombre@correo.cl"
          value={datos.correo}
          onChange={cambiar}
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

        <label>Usuario solicitado <input
          name="usuario"
          type="text"
          autoComplete="username"
          placeholder="Ej: mrojas"
          value={datos.usuario}
          onChange={cambiar}
          maxLength={100}
          className={
            erroresCampos.usuario
              ? "is-invalid"
              : ""
          }
        />

        {erroresCampos.usuario && (
          <span className="invalid-feedback d-block">
            {erroresCampos.usuario}
          </span>
        )}
        </label>

        <label className="sa-full">Motivo de la solicitud <textarea
          name="motivo"
          value={datos.motivo}
          onChange={cambiar}
          rows={4}
          maxLength={2000}
          placeholder="Explica brevemente por qué necesitas acceder al sistema."
          className={
            erroresCampos.motivo
              ? "is-invalid"
              : ""
          }
        />

        <small>
          {datos.motivo.length}/2000 caracteres
        </small>

        {erroresCampos.motivo && (
          <span className="invalid-feedback d-block">
            {erroresCampos.motivo}
          </span>
        )}
        </label>

        <label className="sa-full sa-cv-label">Currículum vitae (obligatorio)
          <span className="sa-cv-hint">Adjunta tu CV en formato PDF, máximo 10 MB. Solo el administrador podrá descargarlo.</span>
          <input
            type="file"
            accept=".pdf,application/pdf"
            className={
              erroresCampos.cv
                ? "is-invalid"
                : ""
            }
            onChange={(e) => {
              setCv(
                e.target.files?.[0] || null
              );

              setErroresCampos((actual) => ({
                ...actual,
                cv: "",
              }));

              setError("");
            }}
          />

          {erroresCampos.cv && (
            <span className="invalid-feedback d-block">
              {erroresCampos.cv}
            </span>
          )}

          {cv && <span className="sa-cv-selected">Archivo seleccionado: {cv.name}</span>}
        </label>
      </div>
      {error && <p className="sa-error" role="alert">{error}</p>}
      <div className="sa-actions"><button type="submit" disabled={cargando}>{cargando ? "Enviando solicitud…" : "Enviar solicitud"}</button></div>
    </form>
  );
}

function Estado({ inicial }) {
  const [correo, setCorreo] = useState(
    inicial.correo || ""
  );

  const [codigo, setCodigo] = useState(
    inicial.codigo || ""
  );

  const [resultado, setResultado] =
    useState(null);

  const [error, setError] =
    useState("");

  const [
    erroresCampos,
    setErroresCampos
  ] = useState({});

  const [cargando, setCargando] =
    useState(false);


  async function consultar(e) {
    e.preventDefault();

    setError("");
    setResultado(null);

    const errores =
      validarConsultaAcceso(
        correo,
        codigo
      );

    if (
      Object.keys(errores).length > 0
    ) {
      setErroresCampos(errores);

      setError(
        "Revisa los datos de la consulta."
      );

      return;
    }

    setErroresCampos({});
    setCargando(true);

    try {
      const respuesta =
        await consultarSolicitudAccesoApi(
          correo.trim(),
          codigo.trim()
        );

      setResultado(respuesta);

    } catch (err) {
      const erroresBackend =
        erroresDesdeApi(err);

      setErroresCampos(
        erroresBackend
      );

      setError(
        err.message ||
        "No fue posible consultar la solicitud."
      );

    } finally {
      setCargando(false);
    }
  }


  return (
    <>
      <form
        className="sa-form"
        onSubmit={consultar}
        noValidate
      >
        <div className="sa-form-grid">

          <label>
            Correo electrónico

            <input
              type="email"
              autoComplete="email"
              value={correo}
              onChange={(e) => {
                setCorreo(
                  e.target.value
                );

                setErroresCampos(
                  (actual) => ({
                    ...actual,
                    correo: "",
                  })
                );

                setError("");
              }}
              className={
                erroresCampos.correo
                  ? "is-invalid"
                  : ""
              }
            />

            {erroresCampos.correo && (
              <span
                className="invalid-feedback d-block"
              >
                {
                  erroresCampos.correo
                }
              </span>
            )}
          </label>


          <label>
            Código de seguimiento

            <input
              value={codigo}
              onChange={(e) => {
                setCodigo(
                  e.target.value
                    .toUpperCase()
                );

                setErroresCampos(
                  (actual) => ({
                    ...actual,
                    codigo: "",
                  })
                );

                setError("");
              }}
              autoComplete="off"
              placeholder="Código entregado al enviar"
              className={
                erroresCampos.codigo
                  ? "is-invalid"
                  : ""
              }
            />

            {erroresCampos.codigo && (
              <span
                className="invalid-feedback d-block"
              >
                {
                  erroresCampos.codigo
                }
              </span>
            )}
          </label>

        </div>


        {error && (
          <p
            className="sa-error"
            role="alert"
          >
            {error}
          </p>
        )}


        <div className="sa-actions">
          <button
            type="submit"
            disabled={cargando}
          >
            {cargando
              ? "Consultando…"
              : "Consultar estado"}
          </button>
        </div>
      </form>


      {resultado && (
        <section
          className="sa-result"
          aria-live="polite"
        >
          <div className="sa-result-head">
            <h3>
              Resultado de tu solicitud
            </h3>

            <span
              className={`sa-status sa-status-${resultado.estado?.toLowerCase()}`}
            >
              {
                etiquetaEstado(
                  resultado.estado
                )
              }
            </span>
          </div>


          {resultado.fechaCreacion && (
            <p>
              <strong>
                Fecha de envío:
              </strong>{" "}
              {
                formatearFecha(
                  resultado.fechaCreacion
                )
              }
            </p>
          )}


          <p>
            <strong>
              Comentarios del administrador:
            </strong>{" "}

            {
              resultado
                .comentarioAdministrador ||
              "Todavía no hay comentarios."
            }
          </p>


          {resultado.estado ===
            "ACEPTADA" && (
            <p>
              Tu solicitud fue aceptada.
              Contacta al administrador
              para coordinar tus
              credenciales.{" "}

              <Link to="/acceso">
                Volver al login
              </Link>.
            </p>
          )}
        </section>
      )}
    </>
  );
}

export default function SolicitudAccesoPage() {
  const [params, setParams] = useSearchParams();
  const tab = params.get("tab") === "estado" ? "estado" : "enviar";
  const [reciente, setReciente] = useState({ correo: "", codigo: "" });
  const [mostrarCodigo, setMostrarCodigo] = useState(false);
  const cambiarTab = (nuevo) => setParams({ tab: nuevo });
  const creada = (datos) => {
    setReciente(datos);
    setMostrarCodigo(true);
    cambiarTab("estado");
  };

  return (
    <div className="sa-page">
      <header className="sa-header">
        <Link to="/acceso" className="sa-back">← Volver al inicio de sesión</Link>
        <span className="sa-brand">AquaChile · Acceso</span>
      </header>
      <main className="sa-main">
        <div className="sa-intro"><FechaHora /><h1>Solicitud de acceso</h1><p>Solicita una cuenta para acceder al sistema o consulta el estado de una solicitud existente.</p></div>
        <nav className="sa-tabs" aria-label="Solicitud de acceso">
          <button type="button" className={tab === "enviar" ? "sa-tab active" : "sa-tab"} aria-current={tab === "enviar" ? "page" : undefined} onClick={() => cambiarTab("enviar")}>Solicitud</button>
          <button type="button" className={tab === "estado" ? "sa-tab active" : "sa-tab"} aria-current={tab === "estado" ? "page" : undefined} onClick={() => cambiarTab("estado")}>Estado de solicitud</button>
        </nav>
        <section className="sa-card">
          <div className="sa-card-heading"><div className="sa-symbol" aria-hidden="true">{tab === "enviar" ? "✉" : "⌕"}</div><div><h2>{tab === "enviar" ? "Formulario de solicitud" : "Consulta tu solicitud"}</h2><p>{tab === "enviar" ? "Completa tus datos. Un administrador revisará tu solicitud." : "Ingresa tu correo y el código recibido al registrarte."}</p></div></div>
          {tab === "enviar" ? <Formulario alCrear={creada} /> : <>
            {mostrarCodigo && <div className="sa-success" role="status"><strong>Solicitud registrada correctamente.</strong><p>Guarda tu código de seguimiento. Lo necesitarás para consultar el estado de tu solicitud.</p><div className="sa-code">{reciente.codigo}</div><button type="button" className="sa-copy" onClick={() => navigator.clipboard?.writeText(reciente.codigo)}>Copiar código</button><p className="sa-small">Por ahora, el código se muestra aquí; el backend todavía no envía correos automáticamente.</p></div>}
            <Estado key={`${reciente.correo}-${reciente.codigo}`} inicial={reciente} />
          </>}
        </section>
      </main>
    </div>
  );
}
