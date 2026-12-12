import {
  correoValido,
  rutValido,
  telefonoValido,
} from "./logica";

function texto(valor) {
  return String(valor ?? "").trim();
}

export function erroresDesdeApi(error, alias = {}) {
  const resultado = {};

  Object.entries(error?.fieldErrors || {}).forEach(
    ([campo, mensaje]) => {
      resultado[alias[campo] || campo] = mensaje;
    }
  );

  return resultado;
}

// OFERTAS

export function validarOferta(formulario) {
  const errores = {};

  if (!texto(formulario.titulo)) {
    errores.titulo = "El cargo es obligatorio.";
  } else if (texto(formulario.titulo).length < 3) {
    errores.titulo =
      "El cargo debe tener al menos 3 caracteres.";
  }

  if (!texto(formulario.area)) {
    errores.area = "Debes seleccionar un área.";
  }

  if (!texto(formulario.ubicacion)) {
    errores.ubicacion =
      "La ubicación es obligatoria.";
  }

  if (!texto(formulario.modalidad)) {
    errores.modalidad =
      "Debes seleccionar una modalidad.";
  }

  if (!texto(formulario.descripcion)) {
    errores.descripcion =
      "La descripción es obligatoria.";
  } else if (
    texto(formulario.descripcion).length < 10
  ) {
    errores.descripcion =
      "La descripción debe tener al menos 10 caracteres.";
  }

  if (
    formulario.requisitos &&
    formulario.requisitos.length > 5000
  ) {
    errores.requisitos =
      "Los requisitos no pueden superar 5000 caracteres.";
  }

  return errores;
}

// POSTULACIÓN PÚBLICA

export function validarPostulacion(
  formulario,
  archivoCv
) {
  const errores = {};

  if (!texto(formulario.nombre)) {
    errores.nombre =
      "El nombre completo es obligatorio.";
  } else if (texto(formulario.nombre).length < 3) {
    errores.nombre =
      "Ingresa un nombre completo válido.";
  }

  if (!texto(formulario.correo)) {
    errores.correo =
      "El correo electrónico es obligatorio.";
  } else if (!correoValido(formulario.correo)) {
    errores.correo =
      "Ingresa un correo electrónico válido.";
  }

  if (!texto(formulario.telefono)) {
    errores.telefono =
      "El teléfono es obligatorio.";
  } else if (!telefonoValido(formulario.telefono)) {
    errores.telefono =
      "Ingresa un teléfono válido, por ejemplo +56 9 1234 5678.";
  }

  if (
    texto(formulario.rut) &&
    !rutValido(formulario.rut)
  ) {
    errores.rut =
      "El RUT ingresado no es válido.";
  }

  if (!archivoCv) {
    errores.cv =
      "Debes adjuntar tu currículum en PDF.";
  } else {
    const nombre = archivoCv.name.toLowerCase();

    if (
      !nombre.endsWith(".pdf") ||
      archivoCv.type !== "application/pdf"
    ) {
      errores.cv =
        "El currículum debe estar en formato PDF.";
    } else if (archivoCv.size > 5_000_000) {
      errores.cv =
        "El currículum no puede superar los 5 MB.";
    }
  }

  return errores;
}

// CANDIDATOS

export function validarCandidato(candidato) {
  const errores = {};

  if (!texto(candidato.nombre)) {
    errores.nombre =
      "El nombre es obligatorio.";
  } else if (texto(candidato.nombre).length < 3) {
    errores.nombre =
      "El nombre debe tener al menos 3 caracteres.";
  }

  if (!texto(candidato.correo)) {
    errores.correo =
      "El correo es obligatorio.";
  } else if (!correoValido(candidato.correo)) {
    errores.correo =
      "Ingresa un correo electrónico válido.";
  }

  if (
    texto(candidato.telefono) &&
    !telefonoValido(candidato.telefono)
  ) {
    errores.telefono =
      "Ingresa un teléfono válido.";
  }

  if (
    texto(candidato.rut) &&
    !rutValido(candidato.rut)
  ) {
    errores.rut =
      "El RUT ingresado no es válido.";
  }

  return errores;
}

// SOLICITUD EVALUACIÓN

export function validarSolicitudEvaluacion(
  solicitud
) {
  const errores = {};

  if (!solicitud.postulacionId) {
    errores.postulacionId =
      "Debes seleccionar una postulación.";
  }

  if (
    solicitud.observaciones?.length > 2000
  ) {
    errores.observaciones =
      "Las observaciones no pueden superar 2000 caracteres.";
  }

  return errores;
}

// SOLICITUD DE ACCESO

export function validarSolicitudAcceso(
  datos,
  cv
) {
  const errores = {};

  if (!texto(datos.nombre)) {
    errores.nombre =
      "El nombre es obligatorio.";
  }

  if (!texto(datos.apellido)) {
    errores.apellido =
      "El apellido es obligatorio.";
  }

  if (!texto(datos.rut)) {
    errores.rut =
      "El RUT es obligatorio.";
  } else if (!rutValido(datos.rut)) {
    errores.rut =
      "El RUT ingresado no es válido.";
  }

  if (!texto(datos.telefono)) {
    errores.telefono =
      "El teléfono es obligatorio.";
  } else if (!telefonoValido(datos.telefono)) {
    errores.telefono =
      "Ingresa un teléfono válido, por ejemplo +56 9 1234 5678.";
  }

  if (!texto(datos.correo)) {
    errores.correo =
      "El correo electrónico es obligatorio.";
  } else if (!correoValido(datos.correo)) {
    errores.correo =
      "Ingresa un correo electrónico válido.";
  }

  if (!texto(datos.usuario)) {
    errores.usuario =
      "El usuario solicitado es obligatorio.";
  } else if (/\s/.test(texto(datos.usuario))) {
    errores.usuario =
      "El usuario no debe contener espacios.";
  }

  if (!texto(datos.motivo)) {
    errores.motivo =
      "Debes explicar el motivo de la solicitud.";
  } else if (texto(datos.motivo).length < 10) {
    errores.motivo =
      "El motivo debe tener al menos 10 caracteres.";
  }

  if (!cv) {
    errores.cv =
      "Debes adjuntar tu currículum vitae.";
  } else if (
    !cv.name.toLowerCase().endsWith(".pdf") ||
    (cv.type && cv.type !== "application/pdf")
  ) {
    errores.cv =
      "El currículum debe estar en formato PDF.";
  } else if (cv.size > 10 * 1024 * 1024) {
    errores.cv =
      "El CV no puede superar los 10 MB.";
  }

  return errores;
}

// CONSULTA SOLICITUD ACCESO

export function validarConsultaAcceso(
  correo,
  codigo
) {
  const errores = {};

  if (!texto(correo)) {
    errores.correo =
      "Ingresa tu correo electrónico.";
  } else if (!correoValido(correo)) {
    errores.correo =
      "Ingresa un correo electrónico válido.";
  }

  if (!texto(codigo)) {
    errores.codigo =
      "Ingresa el código de seguimiento.";
  }

  return errores;
}

// LOGIN

export function validarLogin(
  correo,
  password
) {
  const errores = {};

  if (!texto(correo)) {
    errores.correo =
      "Ingresa tu correo electrónico.";
  } else if (!correoValido(correo)) {
    errores.correo =
      "Ingresa un correo electrónico válido.";
  }

  if (!password) {
    errores.password =
      "Ingresa tu contraseña.";
  }

  return errores;
}