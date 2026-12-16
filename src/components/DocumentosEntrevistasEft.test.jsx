import { useState } from "react";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { cleanup, fireEvent, render, screen, waitFor, within } from "@testing-library/react";
import CarpetaPrivada from "./CarpetaPrivada";
import EntrevistaCalendar from "./EntrevistaCalendar";
import HistorialSolicitudes, { HistorialModal } from "./HistorialSolicitudes";
import { apiFetch, leerSesionApi } from "../apiClient";

vi.mock("../apiClient",()=>({apiFetch:vi.fn(),leerSesionApi:vi.fn()}));
const boton = nombre => screen.getByRole("button",{name:nombre});
const click = nombre => fireEvent.click(boton(nombre));
const carpeta = { nombre:"Ana Ficticia - p1",cv:true,cvNombre:"cv.pdf",documentos:[] };
const evento = {eventoId:"evento-1",estado:"AGENDADA",inicio:"2026-12-20T10:00:00",fin:"2026-12-20T10:45:00",participantes:"eval@example.com",meet:"https://meet.google.com/aaa-bbbb-ccc",calendario:"https://calendar.google.com/calendar/u/0/r"};
beforeEach(()=>vi.resetAllMocks());
afterEach(()=>{cleanup();vi.unstubAllGlobals();vi.restoreAllMocks();});

describe("Carpeta privada EFT",()=>{
  it("abre carpeta, cambia tipo y guarda un informe PDF",async()=>{
    apiFetch.mockResolvedValue(carpeta);
    render(<CarpetaPrivada id="p1"/>);
    click("Abrir carpeta privada");
    await screen.findByText(carpeta.nombre);
    expect(apiFetch).toHaveBeenCalledWith("/api/postulaciones/p1/carpeta");
    const archivo = new File(["%PDF-1.4"],"informe.pdf",{type:"application/pdf"});
    fireEvent.change(screen.getByLabelText("Informe PDF"),{target:{files:[archivo]}});
    fireEvent.submit(boton("Guardar documento").closest("form"));
    await waitFor(()=>expect(apiFetch.mock.calls.some(([,o])=>o?.method==="POST")).toBe(true));
    const llamada=apiFetch.mock.calls.find(([,o])=>o?.method==="POST");
    expect(llamada[0]).toBe("/api/postulaciones/p1/carpeta");
    expect(llamada[1].body.get("tipo")).toBe("INFORME");
    expect(llamada[1].body.get("file").name).toBe("informe.pdf");
    await waitFor(()=>expect(boton("Guardar documento")).toBeEnabled());
    click("Anotación de entrevista");
    expect(screen.getByLabelText("Texto de entrevista")).toHaveValue("");
  });

  it("registra transcripción con consentimiento y muestra documento almacenado",async()=>{
    const doc={id:"d1",tipo:"TRANSCRIPCION",nombre:"transcripcion.txt",autor:"eval@example.com",fecha:"2026-12-16"};
    apiFetch.mockResolvedValueOnce({...carpeta,cv:false}).mockResolvedValueOnce({}).mockResolvedValueOnce({...carpeta,cv:false,documentos:[doc]});
    render(<CarpetaPrivada id="p1" abrirInicialmente/>);
    await screen.findByText("Sin CV");
    click("Transcripción de entrevista");
    const check=screen.getByRole("checkbox");
    expect(check).toBeRequired();
    fireEvent.click(check);
    fireEvent.change(screen.getByLabelText("Texto de entrevista"),{target:{value:"Transcripción ficticia autorizada."}});
    fireEvent.submit(boton("Guardar documento").closest("form"));
    await screen.findByText(doc.nombre);
    const body=apiFetch.mock.calls[1][1].body;
    expect(body.get("consentimiento")).toBe("true");
    expect(body.get("texto")).toContain("ficticia");
    expect(check).not.toBeChecked();
    leerSesionApi.mockReturnValue(null);
    click("Descargar");
    expect(await screen.findByRole("alert")).toHaveTextContent("Inicia sesión nuevamente");
  });

  it("deniega acceso a una carpeta no autorizada",async()=>{
    apiFetch.mockRejectedValue(Object.assign(Error("Prohibido"),{status:403}));
    render(<CarpetaPrivada id="otro" abrirInicialmente/>);
    expect(await screen.findByRole("alert")).toHaveTextContent("Acceso restringido");
    expect(screen.queryByRole("button",{name:"Guardar documento"})).not.toBeInTheDocument();
  });

  it("reintenta carga y muestra errores de descarga y guardado",async()=>{
    apiFetch.mockRejectedValueOnce(Error("Servidor no disponible")).mockResolvedValue(carpeta);
    render(<CarpetaPrivada id="p1" abrirInicialmente/>);
    expect(await screen.findByRole("alert")).toHaveTextContent("Servidor no disponible");
    click("Reintentar");
    await screen.findByText(carpeta.nombre);
    leerSesionApi.mockReturnValue({token:"jwt-ficticio"});
    vi.stubGlobal("fetch",vi.fn().mockResolvedValue({ok:false}));
    click("Descargar CV");
    expect(await screen.findByRole("alert")).toHaveTextContent("No se pudo descargar");
    expect(fetch).toHaveBeenCalledWith(expect.stringContaining("/api/postulaciones/p1/cv"),{headers:{Authorization:"Bearer jwt-ficticio"}});
    click("Anotación de entrevista");
    fireEvent.change(screen.getByLabelText("Texto de entrevista"),{target:{value:"Observación ficticia"}});
    apiFetch.mockRejectedValueOnce(Error("No se guardó"));
    fireEvent.submit(boton("Guardar documento").closest("form"));
    expect(await screen.findByRole("alert")).toHaveTextContent("No se guardó");
  });
});

function Entrevista() {
  const [abierto,setAbierto]=useState(false);
  return <EntrevistaCalendar id="s1" abierto={abierto} setAbierto={setAbierto}/>;
}
describe("Agenda EFT",()=>{
  it("agendar entrevista y consultar enlaces",async()=>{
    apiFetch.mockResolvedValueOnce({}).mockResolvedValueOnce(evento);
    render(<Entrevista/>);
    click("Agendar / ver entrevista");
    await waitFor(()=>expect(boton("Agendar")).toBeEnabled());
    fireEvent.change(screen.getByLabelText(/Fecha y hora/),{target:{value:"2026-12-20T10:00"}});
    fireEvent.change(screen.getByLabelText(/Duracion/),{target:{value:"45"}});
    fireEvent.change(screen.getByLabelText(/Correos de prueba/),{target:{value:"eval@example.com"}});
    fireEvent.submit(boton("Agendar").closest("form"));
    expect(await screen.findByRole("link",{name:"Abrir Meet"})).toHaveAttribute("href",evento.meet);
    expect(screen.getByRole("link",{name:"Ver Calendar"})).toHaveAttribute("href",evento.calendario);
    expect(apiFetch).toHaveBeenCalledWith("/api/solicitudes/s1/entrevista",{method:"PUT",body:JSON.stringify({inicio:"2026-12-20T10:00",minutos:45,participantes:"eval@example.com"})});
    click("Cerrar");
    expect(boton("Agendar / ver entrevista")).toBeInTheDocument();
  });

  it("recupera reserva existente y avisa cuando falla la reprogramación",async()=>{
    apiFetch.mockResolvedValueOnce(evento).mockRejectedValueOnce(Error("Horario no disponible"));
    render(<Entrevista/>);
    click("Agendar / ver entrevista");
    await screen.findByRole("button",{name:"Reprogramar"});
    expect(screen.getByLabelText(/Duracion/)).toHaveValue(45);
    fireEvent.submit(boton("Reprogramar").closest("form"));
    expect(await screen.findByRole("alert")).toHaveTextContent("Horario no disponible");
    expect(screen.getByRole("link",{name:"Abrir Meet"})).toBeInTheDocument();
  });
  it("informa un error de consulta y permite cerrar el formulario",async()=>{
    apiFetch.mockRejectedValueOnce(Error("Sin acceso"));
    render(<Entrevista/>);
    click("Agendar / ver entrevista");
    expect(await screen.findByRole("alert")).toHaveTextContent("Sin acceso");
    click("Cerrar");
    expect(boton("Agendar / ver entrevista")).toBeInTheDocument();
  });
});

describe("Historial persistente EFT",()=>{
  const historial=[{id:"h1",fecha:"2026-12-16T10:00:00Z",accion:"ESTADO",actor:"eval@example.com",solicitudId:"s1",detalle:"PENDIENTE → EN_PROCESO"},
    {id:"h2",fecha:"inválida",accion:"OTRA_ACCION",actor:"admin@example.com",solicitudId:"s2",detalle:"Detalle ficticio"}];
  it("muestra trazabilidad global y permite refrescarla",async()=>{
    apiFetch.mockResolvedValueOnce(historial).mockResolvedValueOnce([]);
    render(<HistorialSolicitudes global/>);
    expect(await screen.findByText("Cambio de estado")).toBeInTheDocument();
    expect(screen.getByText("Sin fecha")).toBeInTheDocument();
    expect(screen.getByText("OTRA_ACCION")).toBeInTheDocument();
    expect(screen.getByText("PENDIENTE → EN_PROCESO")).toBeInTheDocument();
    expect(screen.getByText("s1")).toBeInTheDocument();
    expect(apiFetch).toHaveBeenCalledWith("/api/solicitudes/historial");
    click("Actualizar historial");
    expect(await screen.findByText(/Todavía no hay cambios/)).toBeInTheDocument();
  });

  it("rechaza una respuesta inválida y recupera el historial individual",async()=>{
    apiFetch.mockResolvedValueOnce({}).mockResolvedValueOnce(historial);
    render(<HistorialSolicitudes id="s1"/>);
    expect(await screen.findByRole("alert")).toHaveTextContent("Formato de historial inválido");
    click("Actualizar historial");
    await screen.findByText("Cambio de estado");
    expect(screen.queryByRole("columnheader",{name:"Solicitud"})).not.toBeInTheDocument();
    expect(apiFetch).toHaveBeenCalledWith("/api/solicitudes/s1/historial");
  });

  it("abre historial individual en una ventana y ejecuta cierre",async()=>{
    apiFetch.mockResolvedValue(historial);
    const proto=HTMLDialogElement.prototype;
    const descriptors=["showModal","close"].map(k=>[k,Object.getOwnPropertyDescriptor(proto,k)]);
    Object.defineProperty(proto,"showModal",{configurable:true,value:function(){this.setAttribute("open","");}});
    Object.defineProperty(proto,"close",{configurable:true,value:function(){this.removeAttribute("open");}});
    try {
      const cerrar=vi.fn();
      render(<HistorialModal id="s1" titulo="Ana Ficticia" cerrar={cerrar}/>);
      const dialog=screen.getByRole("dialog",{name:"Historial de solicitud"});
      expect(within(dialog).getByText("Ana Ficticia")).toBeInTheDocument();
      await within(dialog).findByText("Cambio de estado");
      fireEvent.click(within(dialog).getByRole("button",{name:"Cerrar historial"}));
      expect(cerrar).toHaveBeenCalledOnce();
      cleanup();
    } finally {
      for(const [k,d] of descriptors) d?Object.defineProperty(proto,k,d):delete proto[k];
    }
  });
});
