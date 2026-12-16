import logoCorporativo from '../assets/logo-aquachile.png';
import { useState } from "react";
import { Link } from "react-router-dom";
import Icon from "../components/Icon";
import { loginApi, loginEntraSimuladoApi } from "../apiClient";
import { validarLogin } from "../validacionesFormularios";
import "./EntraLogin.css";

const CLAVE_USUARIO = "vcm-usuario-recordado";

function leerUsuarioRecordado() {
  try {
    return localStorage.getItem(CLAVE_USUARIO) ?? "";
  } catch {
    return "";
  }
}

function guardarUsuarioRecordado(valor) {
  try {
    if (valor) {
      localStorage.setItem(
        CLAVE_USUARIO,
        valor
      );
    } else {
      localStorage.removeItem(
        CLAVE_USUARIO
      );
    }
  } catch {
    // El almacenamiento del navegador
    // puede estar deshabilitado.
  }
}

function LoginPage({ onLogin }) {

  const [usuario, setUsuario] =
    useState(leerUsuarioRecordado);

  const [clave, setClave] =
    useState("");

  const [recordar, setRecordar] =
    useState(
      () =>
        leerUsuarioRecordado() !== ""
    );

  const [entraSimulado, setEntraSimulado] = useState(false);
  const [enviando, setEnviando] = useState(false);

  function cambiarAcceso() {
    setEntraSimulado(actual => !actual);
    setClave("");
    setErroresCampos({});
    setMensaje("");
  }

  const [mensaje, setMensaje] =
    useState("");

  const [
    erroresCampos,
    setErroresCampos
  ] = useState({});


  async function enviar(evento) {

    evento.preventDefault();
    if (enviando) return;

    const correo =
      usuario.trim();


    // ========================================
    // VALIDACIÓN FRONTEND
    // ========================================

    const errores =
      validarLogin(
        correo,
        clave
      );


    if (entraSimulado && !errores.correo &&
        !/^[^@\s]+@aquachile\.cl$/i.test(correo)) {
      errores.correo = "Usa una cuenta de prueba @aquachile.cl.";
    }

    if (
      Object.keys(errores).length > 0
    ) {

      setErroresCampos(
        errores
      );

      setMensaje(
        "Revisa los datos de acceso."
      );

      return;
    }


    // Limpiamos errores anteriores
    setErroresCampos({});
    setMensaje("");


    // ========================================
    // LOGIN CONTRA BACKEND
    // ========================================

    setEnviando(true);

    try {

      const sesion = entraSimulado
        ? await loginEntraSimuladoApi(correo, clave)
        : await loginApi(correo, clave);


      guardarUsuarioRecordado(
        recordar
          ? correo
          : ""
      );


      onLogin(
        sesion
      );


    } catch (err) {


      if (err.fieldErrors && Object.keys(err.fieldErrors).length) {
        setErroresCampos(err.fieldErrors);
      }

      // Credenciales incorrectas
      if (
        err.status === 401
      ) {

        setMensaje(
          "Correo o contraseña incorrectos."
        );


      // Usuario sin permisos
      } else if (
        err.status === 403
      ) {

        setMensaje(entraSimulado
          ? "El acceso corporativo simulado requiere una cuenta de prueba autorizada @aquachile.cl."
          : "No tienes permisos para acceder al sistema.");


      // Otros errores
      } else {

        setMensaje(
          err.message ||
          "No fue posible iniciar sesión."
        );
      }
    } finally {
      setEnviando(false);
    }
  }


  return (

    <main className="login-page">

      <div className="login-shell">


        <form
          className={entraSimulado ? "login-card login-card--entra" : "login-card"}
          onSubmit={enviar}
          noValidate
        >


          <img className="login-logo-ac" src={logoCorporativo} alt="AquaChile" /><h1 className="login-titulo">
            Iniciar sesión
          </h1>

          {entraSimulado && (
            <div className="login-entra-aviso" role="note">
              <strong>Microsoft Entra ID · Demo</strong>
              <span>Solo cuentas de prueba @aquachile.cl.</span>
            </div>
          )}

          {/* ============================== */}
          {/* CORREO ELECTRÓNICO             */}
          {/* ============================== */}

          <div className="login-campo-grupo">

            <div className="login-campo">

              <span
                className="login-campo__icono"
                aria-hidden="true"
              >
                <Icon
                  nombre="user"
                  size={16}
                />
              </span>


              <label
                className="visually-hidden"
                htmlFor="login-usuario"
              >
                Correo electrónico
              </label>


              <input
                id="login-usuario"
                type="email"
                autoComplete="username"
                placeholder="Correo electrónico"
                value={usuario}
                disabled={enviando}
                aria-invalid={!!erroresCampos.correo}
                className={
                  erroresCampos.correo
                    ? "is-invalid"
                    : ""
                }
                onChange={(evento) => {

                  setUsuario(
                    evento.target.value
                  );


                  // Elimina solamente
                  // el error del correo
                  setErroresCampos(
                    (actual) => ({
                      ...actual,
                      correo: "",
                    })
                  );


                  // También quitamos
                  // el mensaje general
                  setMensaje("");
                }}
              />

            </div>


            {erroresCampos.correo && (

              <div
                className="login-error-campo"
                role="alert"
              >
                {erroresCampos.correo}
              </div>

            )}

          </div>


          {/* ============================== */}
          {/* CONTRASEÑA                    */}
          {/* ============================== */}

          <div className="login-campo-grupo">

            <div className="login-campo">

              <span
                className="login-campo__icono"
                aria-hidden="true"
              >
                <Icon
                  nombre="lock"
                  size={16}
                />
              </span>


              <label
                className="visually-hidden"
                htmlFor="login-clave"
              >
                Contraseña
              </label>


              <input
                id="login-clave"
                type="password"
                autoComplete="current-password"
                placeholder="Contraseña"
                value={clave}
                disabled={enviando}
                aria-invalid={!!erroresCampos.password}
                className={
                  erroresCampos.password
                    ? "is-invalid"
                    : ""
                }
                onChange={(evento) => {

                  setClave(
                    evento.target.value
                  );


                  // Elimina solamente
                  // el error de contraseña
                  setErroresCampos(
                    (actual) => ({
                      ...actual,
                      password: "",
                    })
                  );


                  // Quitamos mensaje general
                  setMensaje("");
                }}
              />

            </div>


            {erroresCampos.password && (

              <div
                className="login-error-campo"
                role="alert"
              >
                {erroresCampos.password}
              </div>

            )}

          </div>


          {/* ============================== */}
          {/* ERROR GENERAL                 */}
          {/* ============================== */}

          {mensaje && (

            <p
              className="login-mensaje"
              role="alert"
            >
              {mensaje}
            </p>

          )}


          {/* ============================== */}
          {/* RECORDAR USUARIO              */}
          {/* ============================== */}

          <div className="login-opciones">

            <label className="login-recordar">

              <input
                type="checkbox"
                checked={recordar}
                onChange={(evento) =>
                  setRecordar(
                    evento.target.checked
                  )
                }
              />

              Recordarme

            </label>

          </div>


          {/* ============================== */}
          {/* BOTÓN LOGIN                   */}
          {/* ============================== */}

          <button
            type="submit"
            className="login-boton"
            disabled={enviando}
          >
            {enviando ? "INGRESANDO..." : entraSimulado ? "INGRESAR CON ENTRA ID" : "INGRESAR"}
          </button>

          <button
            type="button"
            className={`btn w-100 mt-2 d-flex align-items-center justify-content-center gap-2 ${entraSimulado ? "btn-outline-secondary" : "login-entra-selector"}`}
            onClick={cambiarAcceso}
            disabled={enviando}
            aria-pressed={entraSimulado}
          >
            <Icon nombre="escudo" size={17} />
            {entraSimulado ? "Volver al acceso habitual" : "Microsoft Entra ID · Demo"}
          </button>


          {/* ============================== */}
          {/* LINKS                         */}
          {/* ============================== */}

          <div className="login-accesos">

            <Link
              to="/empleos"
              className="login-olvido"
            >
              Ver ofertas de trabajo
            </Link>


            <Link
              to="/solicitud?tab=enviar"
              className="login-olvido"
            >
              Enviar una solicitud de acceso
            </Link>


            <Link
              to="/solicitud?tab=estado"
              className="login-olvido"
            >
              Ver el estado de mi solicitud
            </Link>

          </div>


        </form>


        {/* ============================== */}
        {/* PANEL DERECHO                 */}
        {/* ============================== */}

        <aside
          className="login-hero"
          aria-hidden="true"
        >

          <h2 className="login-hero__titulo">
            Bienvenido.
          </h2>


          <p className="login-hero__texto">
            Gestiona candidatos,
            indicadores y solicitudes
            del proceso psicolaboral
            en un solo lugar.
          </p>

        </aside>


      </div>

    </main>
  );
}

export default LoginPage;