import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { cleanup, fireEvent, render, screen, within, waitFor } from "@testing-library/react";
import GestionPostgreSQL from "./GestionPostgreSQL";
import { apiFetch } from "../apiClient";

vi.mock("../apiClient",()=>({apiFetch:vi.fn(),leerSesionApi:vi.fn()}));
const candidato={id:"c1",nombre:"Ana Ficticia",correo:"ana@example.com",rut:"12.345.678-5"};
const otro={id:"c2",nombre:"Luis Ficticio",correo:"luis@example.com"};
const oferta={id:"o1",titulo:"Analista de prueba"};
const postulaciones=[{id:"p1",postulanteId:"c1",ofertaId:"o1"},{id:"p2",postulanteId:"c2",ofertaId:"o1"}];
const solicitudBase={id:"s1",postulacionId:"p1",estado:"PENDIENTE",observaciones:"Observación inicial",fechaSolicitud:"2026-12-12",evaluadorId:null};
const usuarios=[{id:"e1",nombre:"Evaluadora ficticia",rol:"EVALUADOR",activo:true},{id:"e2",nombre:"Evaluador inactivo",rol:"EVALUADOR",activo:false}];
let solicitudes, candidatos;
let errorEscritura;
function simular(){
  apiFetch.mockImplementation(async(ruta,opciones={})=>{
    if (opciones.method && opciones.method!=="GET") {
      if(errorEscritura) { const error=errorEscritura;errorEscritura=null;throw error; }
      const datos=JSON.parse(opciones.body);
      if(ruta==="/api/postulantes") candidatos=[...candidatos,{id:"c3",...datos}];
      if(ruta==="/api/solicitudes") solicitudes=[...solicitudes,{id:"s2",...datos}];
      if(ruta==="/api/solicitudes/s1"||ruta==="/api/solicitudes/s1/plazo") solicitudes=solicitudes.map(s=>s.id==="s1"?{...s,...datos}:s);
      return datos;
    }
    switch(ruta){
      case "/api/postulantes":return candidatos;
      case "/api/postulaciones":return postulaciones;
      case "/api/ofertas":return [oferta];
      case "/api/solicitudes":return solicitudes;
      case "/api/usuarios":return usuarios;
      case "/api/postulaciones/p1/carpeta":return {nombre:"Carpeta Ana Ficticia",cv:false,documentos:[]};
      case "/api/solicitudes/s1/historial":return [];
      default: throw Error("Ruta inesperada: "+ruta);
    }
  });
}
const boton = name=>screen.getByRole("button",{name});
const click = name=>fireEvent.click(boton(name));
const cambiar = (campo,valor)=>fireEvent.change(screen.getByLabelText(campo),{target:{value:valor}});
const submit = name=>fireEvent.submit(boton(name).closest("form"));
const registro = ()=>screen.getByRole("row",{name:/Ana Ficticia/});
const verEscritura=(ruta,metodo,body)=>{
  expect(apiFetch).toHaveBeenCalledWith(ruta,expect.objectContaining({method:metodo,body:expect.any(String)}));
  expect(JSON.parse(apiFetch.mock.calls.findLast(([r,o])=>r===ruta&&o?.method===metodo)[1].body)).toMatchObject(body);
};
async function abrir(vista="solicitudes",rolApi="ADMIN") {
  render(<GestionPostgreSQL vista={vista} sesion={{rolApi}}/>);
  await screen.findByRole("row",{name:/Ana Ficticia/});
}
beforeEach(()=>{
  vi.resetAllMocks();
  candidatos=[candidato,otro];solicitudes=[solicitudBase];errorEscritura=null;simular();
});
afterEach(()=>{cleanup();vi.restoreAllMocks();});

describe("Gestión de candidatos EFT",()=>{
  it("valida y crea un candidato, refresca y permite buscar",async()=>{
    await abrir("candidatos");
    click("+ Agregar candidato");
    submit("Guardar candidato");
    expect(screen.getByRole("alert")).toHaveTextContent("Revisa los campos");
    cambiar(/Nombre completo/,"Nuevo Candidato");
    // El mensaje de validación puede formar parte de la etiqueta.
    fireEvent.change(screen.getByPlaceholderText("nombre@correo.cl"),{target:{value:"nuevo@example.com"}});
    submit("Guardar candidato");
    expect(await screen.findByText("Candidato registrado correctamente.")).toBeInTheDocument();
    expect(screen.getByText("Nuevo Candidato")).toBeInTheDocument();
    verEscritura("/api/postulantes","POST",{nombre:"Nuevo Candidato",correo:"nuevo@example.com"});
    cambiar("Buscar registros","nuevo");
    expect(screen.queryByText("Ana Ficticia")).not.toBeInTheDocument();
    expect(screen.getByText("Nuevo Candidato")).toBeInTheDocument();
    click("Actualizar desde PostgreSQL");
    await screen.findByText("Nuevo Candidato");
  });

  it("evita duplicados y presenta los errores de campo de la API",async()=>{
    await abrir("candidatos");
    click("+ Agregar candidato");
    cambiar(/Nombre completo/,"Persona ficticia");
    fireEvent.change(screen.getByPlaceholderText("nombre@correo.cl"),{target:{value:candidato.correo}});
    submit("Guardar candidato");
    expect(screen.getByRole("alert")).toHaveTextContent("Ya existe un candidato");
    expect(apiFetch.mock.calls.some(([,o])=>o?.method==="POST")).toBe(false);
    fireEvent.change(screen.getByPlaceholderText("nombre@correo.cl"),{target:{value:"otra@example.com"}});
    errorEscritura=Object.assign(Error("No fue posible registrar"),{fieldErrors:{correo:"Correo no admitido"}});
    submit("Guardar candidato");
    expect(await screen.findByRole("alert")).toHaveTextContent("No fue posible registrar");
    expect(screen.getByText("Correo no admitido")).toBeInTheDocument();
  });

  it("oculta carpetas privadas al analista y no consulta solicitudes",async()=>{
    await abrir("candidatos","ANALISTA_RECLUTAMIENTO");
    expect(screen.queryByRole("columnheader",{name:"Carpeta privada"})).not.toBeInTheDocument();
    expect(apiFetch).not.toHaveBeenCalledWith("/api/solicitudes");
    expect(boton("+ Agregar candidato")).toBeInTheDocument();
  });

  it("abre y cierra la carpeta privada desde el candidato",async()=>{
    const proto=HTMLDialogElement.prototype;
    const descriptors=["showModal","close"].map(k=>[k,Object.getOwnPropertyDescriptor(proto,k)]);
    Object.defineProperty(proto,"showModal",{configurable:true,value:function(){this.setAttribute("open","");}});
    Object.defineProperty(proto,"close",{configurable:true,value:function(){this.removeAttribute("open");}});
    try{
      await abrir("candidatos");
      fireEvent.click(within(registro()).getByRole("button",{name:oferta.titulo}));
      const dialog=screen.getByRole("dialog",{name:"Carpeta privada"});
      expect(await within(dialog).findByText("Carpeta Ana Ficticia")).toBeInTheDocument();
      fireEvent.click(within(dialog).getByRole("button",{name:"Cerrar carpeta"}));
      expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
      cleanup();
    }finally{
      for(const [k,d] of descriptors) d?Object.defineProperty(proto,k,d):delete proto[k];
    }
  });
});

describe("Gestión de solicitudes EFT",()=>{
  it("valida una solicitud y registra una postulación sin solicitud",async()=>{
    await abrir();
    click("+ Nueva solicitud");
    submit("Guardar solicitud");
    expect(screen.getByRole("alert")).toHaveTextContent("Revisa los datos");
    const form=boton("Guardar solicitud").closest("form");
    fireEvent.change(within(form).getByRole("combobox"),{target:{value:"p2"}});
    fireEvent.change(within(form).getByRole("textbox"),{target:{value:"Entrevista de demostración"}});
    submit("Guardar solicitud");
    expect(await screen.findByText("Solicitud de evaluación creada correctamente.")).toBeInTheDocument();
    verEscritura("/api/solicitudes","POST",{postulacionId:"p2",estado:"PENDIENTE",observaciones:"Entrevista de demostración",evaluadorId:null});
    expect(screen.getByRole("row",{name:/Luis Ficticio/})).toBeInTheDocument();
  });

  it("muestra un error de registro de solicitud",async()=>{
    await abrir();
    click("+ Nueva solicitud");
    const form=boton("Guardar solicitud").closest("form");
    fireEvent.change(within(form).getByRole("combobox"),{target:{value:"p2"}});
    errorEscritura=Object.assign(Error("Solicitud rechazada"),{fieldErrors:{postulacionId:"Ya fue registrada"}});
    submit("Guardar solicitud");
    expect(await screen.findByRole("alert")).toHaveTextContent("Solicitud rechazada");
    expect(screen.getByText("Ya fue registrada")).toBeInTheDocument();
  });

  it("asigna evaluador activo, define plazo y cambia el estado real",async()=>{
    await abrir();
    await screen.findByRole("option",{name:"Evaluadora ficticia"});
    expect(screen.queryByRole("option",{name:"Evaluador inactivo"})).not.toBeInTheDocument();
    cambiar("Evaluador de Ana Ficticia","e1");
    await screen.findByText("Evaluador actualizado correctamente.");
    verEscritura("/api/solicitudes/s1","PUT",{evaluadorId:"e1",estado:"PENDIENTE"});
    cambiar(/Fecha límite/,"2026-12-28");
    submit("Guardar plazo");
    await screen.findByText("Fecha límite actualizada.");
    verEscritura("/api/solicitudes/s1/plazo","PATCH",{fechaLimite:"2026-12-28"});
    cambiar("Estado de Ana Ficticia","En proceso");
    await screen.findByText("Estado actualizado en PostgreSQL.");
    verEscritura("/api/solicitudes/s1","PUT",{estado:"EN_PROCESO",evaluadorId:"e1"});
    cambiar("Estado de Ana Ficticia","Finalizada");
    await screen.findByText("Estado actualizado en PostgreSQL.");
    verEscritura("/api/solicitudes/s1","PUT",{estado:"FINALIZADA",fechaEvaluacion:expect.stringMatching(/^\d{4}-\d{2}-\d{2}$/)});
  });

  it("el evaluador edita observaciones pero no puede asignar evaluadores ni guardar plazos",async()=>{
    await abrir("solicitudes","EVALUADOR");
    expect(screen.queryByRole("button",{name:"+ Nueva solicitud"})).not.toBeInTheDocument();
    expect(screen.queryByLabelText("Evaluador de Ana Ficticia")).not.toBeInTheDocument();
    expect(screen.queryByRole("button",{name:"Guardar plazo"})).not.toBeInTheDocument();
    click("Editar observaciones");
    cambiar("Editar observaciones","Resultado ficticio");
    click("Cancelar");
    expect(screen.getByText("Observación inicial")).toBeInTheDocument();
    click("Editar observaciones");
    cambiar("Editar observaciones","Resultado ficticio");
    click("Guardar");
    await screen.findByText("Observaciones guardadas en PostgreSQL.");
    verEscritura("/api/solicitudes/s1","PUT",{observaciones:"Resultado ficticio"});
    expect(screen.getByText("Resultado ficticio")).toBeInTheDocument();
  });

  it("informa errores de carga y ausencia de solicitudes asignadas",async()=>{
    apiFetch.mockRejectedValueOnce(Error("Sin conexión"));
    render(<GestionPostgreSQL vista="solicitudes" sesion={{rolApi:"EVALUADOR"}}/>);
    expect(await screen.findByRole("alert")).toHaveTextContent("Sin conexión");
    solicitudes=[];
    click("Actualizar desde PostgreSQL");
    expect(await screen.findByText("No tienes solicitudes de evaluación asignadas.")).toBeInTheDocument();
  });

  it("informa el error si falla una actualización de estado",async()=>{
    await abrir("solicitudes","EVALUADOR");
    errorEscritura=Error("No autorizado");
    cambiar("Estado de Ana Ficticia","En proceso");
    expect(await screen.findByRole("alert")).toHaveTextContent("No autorizado");
    await waitFor(()=>expect(screen.getByLabelText("Estado de Ana Ficticia")).toHaveValue("Pendiente"));
  });
});
