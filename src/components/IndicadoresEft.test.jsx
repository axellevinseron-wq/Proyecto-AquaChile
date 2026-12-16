import { afterEach, beforeEach, expect, it, vi } from "vitest";
import { cleanup, fireEvent, render, screen, within } from "@testing-library/react";
import DashboardJefatura from "./DashboardJefatura";
import { apiFetch } from "../apiClient";

vi.mock("../apiClient",()=>({apiFetch:vi.fn()}));
beforeEach(()=>vi.resetAllMocks());
afterEach(()=>cleanup());
const datos={
  fechaConsulta:"2026-12-16",total:2,pendientes:1,enProceso:1,finalizadas:0,vencidas:1,sinPlazo:1,sinAsignar:1,otrosEstados:1,
  carga:[{evaluadorId:"e1",nombre:"Evaluador ficticio",activo:false,pendientes:1,enProceso:1,finalizadas:0,vencidas:1}],
  entrevistas:[{solicitudId:"s1",candidato:"Ana Ficticia",evaluador:"Evaluador ficticio",inicio:"2026-12-20T12:30:00",estado:"AGENDADA"}],
  solicitudes:[{id:"s1",candidato:"Ana Ficticia",oferta:"Cargo A",evaluador:"Evaluador ficticio",evaluadorId:"e1",estado:"EN_PROCESO",fechaLimite:"2026-12-15",plazo:"VENCIDA"},
    {id:"s2",candidato:"Luis Ficticio",oferta:"Cargo B",evaluador:"Sin asignar",estado:"PENDIENTE",plazo:"SIN_PLAZO"}]
};
it("muestra carga, entrevistas y filtros combinados reales",async()=>{
  apiFetch.mockImplementation(async ruta=>ruta==="/api/dashboard/jefatura"?datos:[]);
  render(<DashboardJefatura/>);
  expect(await screen.findByText("Inactivo")).toBeInTheDocument();
  expect(screen.getByText(/Solicitudes con otros estados: 1/)).toBeInTheDocument();
  fireEvent.click(screen.getByRole("button",{name:"Evaluador",exact:true}));
  expect(screen.getByText("Agendada")).toBeInTheDocument();
  expect(screen.getByText("20/12/2026 12:30")).toBeInTheDocument();
  const seguimiento=screen.getByRole("heading",{name:"Seguimiento de plazos"}).closest("section");
  const panel=within(seguimiento);
  fireEvent.change(panel.getByLabelText("Evaluador"),{target:{value:"sin"}});
  expect(panel.getByText("Luis Ficticio")).toBeInTheDocument();
  expect(panel.queryByText("Ana Ficticia")).not.toBeInTheDocument();
  fireEvent.change(panel.getByLabelText("Estado"),{target:{value:"EN_PROCESO"}});
  expect(panel.getByText("No hay solicitudes que coincidan con los filtros.")).toBeInTheDocument();
  fireEvent.change(panel.getByLabelText("Estado"),{target:{value:""}});
  fireEvent.change(panel.getByLabelText("Evaluador"),{target:{value:""}});
  fireEvent.change(panel.getByLabelText("Buscar"),{target:{value:"Cargo A"}});
  expect(panel.getByText("Ana Ficticia")).toBeInTheDocument();
  expect(panel.queryByText("Luis Ficticio")).not.toBeInTheDocument();
});
it("informa formatos inesperados y recupera indicadores al actualizar",async()=>{
  apiFetch.mockImplementationOnce(async()=>({total:2})).mockImplementation(async ruta=>ruta==="/api/dashboard/jefatura"?datos:[]);
  render(<DashboardJefatura/>);
  expect(await screen.findByRole("alert")).toHaveTextContent("Respuesta de indicadores inválida");
  fireEvent.click(screen.getByRole("button",{name:"Actualizar indicadores"}));
  expect(await screen.findByText("Inactivo")).toBeInTheDocument();
  expect(screen.queryByRole("alert")).not.toBeInTheDocument();
});
