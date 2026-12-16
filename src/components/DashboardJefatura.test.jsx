import { render, screen, fireEvent } from "@testing-library/react";
import { it, expect, vi } from "vitest";
import DashboardJefatura from "./DashboardJefatura";
import { apiFetch } from "../apiClient";
vi.mock("../apiClient",()=>({apiFetch:vi.fn()}));
it("muestra datos de jefatura y permite filtrar por plazo sin editar solicitudes",async()=>{
    apiFetch.mockImplementation(async ruta=>{
        if(ruta==="/api/solicitudes/historial") return [];
        if(ruta!=="/api/dashboard/jefatura") throw Error("Ruta inesperada");
        return {fechaConsulta:"2026-12-16",total:2,pendientes:1,enProceso:1,finalizadas:0,
            otrosEstados:0,vencidas:1,sinPlazo:1,sinAsignar:1,carga:[],entrevistas:[],
            solicitudes:[
                {id:"s1",candidato:"Ana Ejemplo",oferta:"Cargo A",evaluador:"Eval A",evaluadorId:"e1",estado:"EN_PROCESO",fechaLimite:"2026-12-15",plazo:"VENCIDA"},
                {id:"s2",candidato:"Beto Ejemplo",oferta:"Cargo B",evaluador:"Sin asignar",estado:"PENDIENTE",plazo:"SIN_PLAZO"},
            ]};
    });
    render(<DashboardJefatura/>);
    const resumen=await screen.findByRole("button",{name:"Resumen general"});
    const evaluador=screen.getByRole("button",{name:"Evaluador",exact:true});
    expect(resumen).toHaveAttribute("aria-pressed","true");
    expect(screen.getByRole("heading",{name:"Carga por evaluador"})).toBeInTheDocument();
    expect(screen.getByRole("heading",{name:"Últimos cambios en solicitudes"})).toBeInTheDocument();
    expect(screen.queryByRole("heading",{name:"Seguimiento de plazos"})).not.toBeInTheDocument();
    expect(screen.getByText("Solicitudes").closest(".jefatura-kpi")).toHaveClass("jefatura-kpi--solicitudes");
    expect(screen.getByText("Sin plazo").closest(".jefatura-kpi")).toHaveClass("jefatura-kpi--sin-plazo");

    fireEvent.click(evaluador);
    expect(evaluador).toHaveAttribute("aria-pressed","true");
    expect(resumen).toHaveAttribute("aria-pressed","false");
    expect(screen.getByRole("heading",{name:"Próximas entrevistas"})).toBeInTheDocument();
    expect(screen.getByRole("heading",{name:"Seguimiento de plazos"})).toBeInTheDocument();
    expect(screen.queryByRole("heading",{name:"Carga por evaluador"})).not.toBeInTheDocument();
    expect(screen.queryByRole("heading",{name:"Últimos cambios en solicitudes"})).not.toBeInTheDocument();
    expect(screen.getByText("Ana Ejemplo")).toBeInTheDocument();
    expect(screen.getByText("Beto Ejemplo")).toBeInTheDocument();
    fireEvent.change(screen.getByLabelText("Plazo"),{target:{value:"VENCIDA"}});
    expect(screen.getByText("Ana Ejemplo")).toBeInTheDocument();
    expect(screen.queryByText("Beto Ejemplo")).not.toBeInTheDocument();

    fireEvent.click(resumen);
    expect(screen.getByRole("heading",{name:"Carga por evaluador"})).toBeInTheDocument();
    expect(screen.queryByRole("heading",{name:"Próximas entrevistas"})).not.toBeInTheDocument();
    fireEvent.click(evaluador);
    expect(screen.getByLabelText("Plazo")).toHaveValue("VENCIDA");
    expect(screen.getByText("Ana Ejemplo")).toBeInTheDocument();
    expect(screen.queryByText("Beto Ejemplo")).not.toBeInTheDocument();
    expect(apiFetch.mock.calls.filter(([ruta])=>ruta==="/api/dashboard/jefatura")).toHaveLength(1);
    expect(screen.queryByRole("button",{name:/guardar/i})).not.toBeInTheDocument();
});
