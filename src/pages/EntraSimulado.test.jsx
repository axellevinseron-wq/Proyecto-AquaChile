import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { cleanup, fireEvent, render, screen, waitFor } from "@testing-library/react";
import { MemoryRouter } from "react-router-dom";
import LoginPage from "./LoginPage";
import { leerSesionApi } from "../apiClient";

describe("Acceso corporativo simulado", () => {
  beforeEach(() => {
    sessionStorage.clear();
    localStorage.clear();
    vi.stubGlobal("fetch", vi.fn());
  });
  afterEach(() => { cleanup(); vi.unstubAllGlobals(); });

  function abrir() {
    const onLogin = vi.fn();
    render(<MemoryRouter><LoginPage onLogin={onLogin} /></MemoryRouter>);
    fireEvent.click(screen.getByRole("button", { name: "Microsoft Entra ID · Demo" }));
    return onLogin;
  }

  function completar(correo, password) {
    fireEvent.change(screen.getByPlaceholderText("Correo electrónico"), { target: { value: correo } });
    fireEvent.change(screen.getByPlaceholderText("Contraseña"), { target: { value: password } });
    fireEvent.click(screen.getByRole("button", { name: "INGRESAR CON ENTRA ID" }));
  }

  it("valida cuenta corporativa y utiliza el JWT y rol del backend", async () => {
    const onLogin = abrir();
    expect(screen.getByText("Microsoft Entra ID · Demo")).toBeInTheDocument();
    fetch.mockResolvedValue({
      ok: true, status: 200,
      json: async () => ({
        token: "jwt-entra-demo", nombre: "Jefatura", correo: "jefatura@aquachile.cl", rol: "ADMIN",
      }),
    });
    completar("jefatura@aquachile.cl", "clave-demo");
    await waitFor(() => expect(onLogin).toHaveBeenCalledWith(expect.objectContaining({
      rolApi: "ADMIN", proveedor: "ENTRA_SIMULADO", correo: "jefatura@aquachile.cl",
    })));
    expect(leerSesionApi().token).toBe("jwt-entra-demo");
    expect(fetch).toHaveBeenCalledWith(
      expect.stringContaining("/api/auth/entra-simulado"),
      expect.objectContaining({
        method: "POST",
        body: JSON.stringify({ correo: "jefatura@aquachile.cl", password: "clave-demo" }),
      }),
    );
  });

  it("rechaza dominios que imitan el corporativo sin llamar a la API", () => {
    const onLogin = abrir();
    completar("persona@aquachile.cl.ejemplo.cl", "clave");
    expect(screen.getByText("Usa una cuenta de prueba @aquachile.cl.")).toBeInTheDocument();
    expect(fetch).not.toHaveBeenCalled();
    expect(onLogin).not.toHaveBeenCalled();
  });

  it("muestra el error cuando el servidor rechaza las credenciales", async () => {
    const onLogin = abrir();
    fetch.mockResolvedValue({
      ok: false, status: 401,
      json: async () => ({ message: "Credenciales inválidas" }),
    });
    completar("jefatura@aquachile.cl", "incorrecta");
    expect(await screen.findByText("Correo o contraseña incorrectos.")).toBeInTheDocument();
    expect(onLogin).not.toHaveBeenCalled();
    expect(leerSesionApi()).toBeNull();
  });

  it("permite regresar al inicio habitual y borra la contraseña del otro modo", () => {
    abrir();
    fireEvent.change(screen.getByPlaceholderText("Contraseña"), { target: { value: "temporal" } });
    fireEvent.click(screen.getByRole("button", { name: "Volver al acceso habitual" }));
    expect(screen.getByRole("button", { name: "INGRESAR" })).toBeInTheDocument();
    expect(screen.getByPlaceholderText("Contraseña")).toHaveValue("");
  });
});
