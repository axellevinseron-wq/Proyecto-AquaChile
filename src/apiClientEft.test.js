import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { apiFetch, guardarSesionApi, leerSesionApi, loginApi, verificarSesionApi } from "./apiClient";

describe("API EFT: errores, sesiones y documentos", () => {
  const respuesta = (status, datos) => ({status, ok: status >= 200 && status < 300, json: async () => datos});
  beforeEach(() => {
    sessionStorage.clear();
    localStorage.clear();
    vi.stubGlobal("fetch", vi.fn());
  });
  afterEach(() => vi.unstubAllGlobals());

  it.each([
    [400, "Revisa los datos ingresados."],
    [401, "Tu sesión no es válida."],
    [403, "No tienes permisos"],
    [404, "El registro solicitado no fue encontrado."],
    [409, "Ya existe un registro"],
    [500, "Ocurrió un problema en el servidor."],
    [503, "Error HTTP 503"],
  ])("interpreta HTTP %i sin detalle del servidor", async (status, mensaje) => {
    fetch.mockResolvedValue(respuesta(status, {}));
    await expect(apiFetch("/api/solicitudes")).rejects.toMatchObject({
      status, message: expect.stringContaining(mensaje), fieldErrors: {},
    });
  });

  it("conserva errores de campo y prioriza el detalle HTTP", async () => {
    fetch.mockResolvedValue(respuesta(400, {
      detail: "Datos inválidos", message: "Error",
      errors: [{field:"correo",message:"Correo duplicado"}, {field:"nombre"}, {message:"sin campo"}],
    }));
    await expect(apiFetch("/api/postulantes")).rejects.toMatchObject({
      message:"Datos inválidos", fieldErrors:{correo:"Correo duplicado",nombre:"Valor inválido."}
    });
    fetch.mockResolvedValue(respuesta(400,{errors:{rut:"RUT inválido"}}));
    await expect(apiFetch("/api/postulantes")).rejects.toMatchObject({fieldErrors:{rut:"RUT inválido"}});
    fetch.mockResolvedValue(respuesta(400,{errors:"inválido"}));
    await expect(apiFetch("/api/postulantes")).rejects.toMatchObject({fieldErrors:{}});
  });

  it("maneja fallos de red y cuerpos de error que no son JSON", async () => {
    fetch.mockRejectedValueOnce(new Error("Red"));
    await expect(apiFetch("/api/health")).rejects.toMatchObject({status:0,fieldErrors:{},message:expect.stringContaining("No fue posible conectar")});
    fetch.mockResolvedValueOnce({ok:false,status:500,json:async()=>{throw Error("HTML");}});
    await expect(apiFetch("/api/health")).rejects.toMatchObject({status:500});
  });

  it("transfiere FormData sin fijar Content-Type y admite HTTP 204", async () => {
    guardarSesionApi({token:"jwt-ficticio",correo:"eval@example.com"});
    const body = new FormData();
    body.append("texto","Documento ficticio");
    fetch.mockResolvedValue(respuesta(204,undefined));
    await expect(apiFetch("/api/postulaciones/p1/carpeta",{method:"POST",body})).resolves.toBeNull();
    const opciones = fetch.mock.calls[0][1];
    expect(opciones.body).toBe(body);
    expect(opciones.headers.get("Authorization")).toBe("Bearer jwt-ficticio");
    expect(opciones.headers.has("Content-Type")).toBe(false);
  });

  it("restaura sesiones válidas y limpia sesiones expiradas", async () => {
    await expect(verificarSesionApi()).resolves.toBeNull();
    expect(fetch).not.toHaveBeenCalled();
    const sesion={token:"abc"};
    guardarSesionApi(sesion);
    fetch.mockResolvedValueOnce(respuesta(200,{nombre:"Evaluador ficticio"}));
    await expect(verificarSesionApi()).resolves.toEqual(sesion);
    expect(fetch.mock.calls[0][0]).toContain("/api/auth/me");
    fetch.mockResolvedValueOnce(respuesta(403,{}));
    await expect(verificarSesionApi()).resolves.toBeNull();
    expect(leerSesionApi()).toBeNull();
    sessionStorage.setItem("aquachile-sesion-api","{");
    expect(leerSesionApi()).toBeNull();
  });

  it.each([["EVALUADOR","Evaluador",true],["ANALISTA_RECLUTAMIENTO","Analista",false]])(
    "interpreta el rol %s", async (rol, nombre, solicitudes) => {
      fetch.mockResolvedValue(respuesta(200,{token:"abc",rol}));
      const sesion=await loginApi("prueba@example.com","clave-ficticia");
      expect(sesion).toMatchObject({rol:nombre,correo:"prueba@example.com",permisos:{solicitudes}});
    }
  );

  it("rechaza un inicio de sesión sin JWT", async () => {
    fetch.mockResolvedValue(respuesta(200,{rol:"ADMIN"}));
    await expect(loginApi("prueba@example.com","clave-ficticia")).rejects.toThrow("token JWT");
    expect(leerSesionApi()).toBeNull();
  });
});
