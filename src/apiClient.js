import { registrarOperacion } from "./actividadLocal";

const API = import.meta.env.VITE_API_URL || "http://localhost:8080";

const CLAVE = "aquachile-sesion-api";

export function leerSesionApi() {
  try {
    const guardado = sessionStorage.getItem(CLAVE);
    return guardado ? JSON.parse(guardado) : null;
  } catch {
    return null;
  }
}

export function guardarSesionApi(sesion) {
  if (sesion) {
    sessionStorage.setItem(CLAVE, JSON.stringify(sesion));
  } else {
    sessionStorage.removeItem(CLAVE);
  }
}

// Convierte los errores que vienen del backend en:
//
// {
//   correo: "Ingresa un correo válido",
//   nombre: "El nombre es obligatorio"
// }
function normalizarErroresCampos(errors) {
  if (!errors) return {};

  if (Array.isArray(errors)) {
    return errors.reduce((resultado, error) => {
      if (error?.field) {
        resultado[error.field] = error.message || "Valor inválido.";
      }
      return resultado;
    }, {});
  }

  if (typeof errors === "object") {
    return errors;
  }

  return {};
}

function mensajeSegunEstado(status) {
  switch (status) {
    case 400:
      return "Revisa los datos ingresados.";
    case 401:
      return "Tu sesión no es válida. Inicia sesión nuevamente.";
    case 403:
      return "No tienes permisos para realizar esta acción.";
    case 404:
      return "El registro solicitado no fue encontrado.";
    case 409:
      return "Ya existe un registro con estos datos.";
    case 500:
      return "Ocurrió un problema en el servidor. Intenta nuevamente.";
    default:
      return `Error HTTP ${status}`;
  }
}

export async function apiFetch(ruta, opciones = {}) {
  const sesion = leerSesionApi();

  const headers = new Headers(opciones.headers || {});

  if (sesion?.token) {
    headers.set("Authorization", `Bearer ${sesion.token}`);
  }

  if (
    opciones.body &&
    !(opciones.body instanceof FormData)
  ) {
    headers.set("Content-Type", "application/json");
  }

  let respuesta;

  try {
    respuesta = await fetch(`${API}${ruta}`, {
      ...opciones,
      headers,
    });
  } catch {
    const error = new Error(
      "No fue posible conectar con el servidor. Verifica que el backend esté iniciado."
    );

    error.status = 0;
    error.fieldErrors = {};

    throw error;
  }

  if (respuesta.status === 401) {
    guardarSesionApi(null);
  }

  if (!respuesta.ok) {
    const datosError = await respuesta.json().catch(() => ({}));

    const error = new Error(
      datosError.detail ||
      datosError.message ||
      mensajeSegunEstado(respuesta.status)
    );

    error.status = respuesta.status;
    error.fieldErrors = normalizarErroresCampos(datosError.errors);
    error.data = datosError;

    throw error;
  }

  registrarOperacion(sesion, ruta, String(opciones.method || "GET").toUpperCase());
  if (respuesta.status === 204) {
    return null;
  }

  return respuesta.json();
}

async function iniciarSesionApi(ruta, correo, password, proveedor) {
  const respuesta = await apiFetch(ruta, {
    method: "POST",
    body: JSON.stringify({
      correo,
      password,
    }),
  });

  if (!respuesta.token) {
    throw new Error("El servidor no devolvió un token JWT.");
  }

  const sesion = {
    token: respuesta.token,
    usuario: respuesta.nombre || respuesta.correo || correo,
    correo: respuesta.correo || correo,
    rolApi: respuesta.rol,

    rol:
      respuesta.rol === "ADMIN"
        ? "Administrador"
        : respuesta.rol === "EVALUADOR"
          ? "Evaluador"
          : "Analista",

    permisos: {
      indicadores: true,
      candidatos: true,
      solicitudes:
        respuesta.rol !== "ANALISTA_RECLUTAMIENTO",
    },
  };

  if (proveedor) sesion.proveedor = proveedor;
  guardarSesionApi(sesion);

  return sesion;
}

export function loginApi(correo, password) {
  return iniciarSesionApi("/api/auth/login", correo, password);
}

export function loginEntraSimuladoApi(correo, password) {
  return iniciarSesionApi("/api/auth/entra-simulado", correo, password, "ENTRA_SIMULADO");
}

export async function obtenerUsuarioActualApi() {
  return apiFetch("/api/auth/me");
}

export async function verificarSesionApi() {
  const sesion = leerSesionApi();

  if (!sesion?.token) {
    return null;
  }

  try {
    await obtenerUsuarioActualApi();
    return sesion;
  } catch {
    guardarSesionApi(null);
    return null;
  }
}