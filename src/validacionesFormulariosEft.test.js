import { describe, expect, it } from "vitest";
import {
  erroresDesdeApi, validarOferta, validarCandidato, validarPostulacion,
  validarSolicitudEvaluacion, validarSolicitudAcceso, validarConsultaAcceso, validarLogin,
} from "./validacionesFormularios";

describe("Validadores EFT", () => {
  const pdf={name:"cv.pdf",type:"application/pdf",size:2000};
  const persona={nombre:"Ana Ficticia",correo:"ana@example.com",telefono:"+56 9 1234 5678",rut:"12.345.678-5"};

  it("valida los campos obligatorios y longitudes de ofertas", () => {
    expect(Object.keys(validarOferta({}))).toEqual(expect.arrayContaining(["titulo","area","ubicacion","modalidad","descripcion"]));
    const oferta={titulo:"Analista",area:"Personas",ubicacion:"Puerto Montt",modalidad:"HIBRIDA",descripcion:"Descripción ficticia válida."};
    expect(validarOferta(oferta)).toEqual({});
    expect(validarOferta({...oferta,titulo:"A",descripcion:"Corta",requisitos:"x".repeat(5001)})).toMatchObject({
      titulo:expect.any(String), descripcion:expect.any(String), requisitos:expect.any(String)
    });
    expect(validarOferta({...oferta,requisitos:"x".repeat(5000)})).toEqual({});
  });

  it("valida candidatos y permite datos opcionales vacíos", () => {
    expect(validarCandidato({})).toMatchObject({nombre:expect.any(String),correo:expect.any(String)});
    expect(validarCandidato({nombre:"A",correo:"no-es-correo",telefono:"1",rut:"abc"})).toMatchObject({
      nombre:expect.any(String),correo:expect.any(String),telefono:expect.any(String),rut:expect.any(String)
    });
    expect(validarCandidato({nombre:persona.nombre,correo:persona.correo})).toEqual({});
  });

  it("controla postulación, tamaño y tipo de CV", () => {
    expect(validarPostulacion({},null)).toMatchObject({
      nombre:expect.any(String),correo:expect.any(String),telefono:expect.any(String),cv:expect.any(String)
    });
    expect(validarPostulacion({...persona,rut:""},pdf)).toEqual({});
    expect(validarPostulacion({...persona,nombre:"A",correo:"x",telefono:"1",rut:"x"},pdf)).toMatchObject({
      nombre:expect.any(String),correo:expect.any(String),telefono:expect.any(String),rut:expect.any(String)
    });
    expect(validarPostulacion({...persona,rut:""},{...pdf,name:"cv.txt"}).cv).toContain("PDF");
    expect(validarPostulacion({...persona,rut:""},{...pdf,size:5000001}).cv).toContain("5 MB");
    expect(validarPostulacion({...persona,rut:""},{...pdf,size:5000000})).toEqual({});
  });

  it("valida solicitudes y el límite de observaciones", () => {
    expect(validarSolicitudEvaluacion({observaciones:"x".repeat(2001)})).toMatchObject({postulacionId:expect.any(String),observaciones:expect.any(String)});
    expect(validarSolicitudEvaluacion({postulacionId:"p1",observaciones:"x".repeat(2000)})).toEqual({});
  });

  it("valida credenciales, consulta de acceso y errores devueltos desde la API", () => {
    expect(validarLogin("","")).toMatchObject({correo:expect.any(String),password:expect.any(String)});
    expect(validarLogin("incorrecto","clave")).toHaveProperty("correo");
    expect(validarLogin(persona.correo,"clave ficticia")).toEqual({});
    expect(validarConsultaAcceso("","")).toMatchObject({correo:expect.any(String),codigo:expect.any(String)});
    expect(validarConsultaAcceso("incorrecto","abc")).toHaveProperty("correo");
    expect(validarConsultaAcceso(persona.correo,"ABC")).toEqual({});
    expect(erroresDesdeApi({fieldErrors:{nombreApi:"Error",correo:"Correo"}},{nombreApi:"nombre"})).toEqual({nombre:"Error",correo:"Correo"});
    expect(erroresDesdeApi(null)).toEqual({});
  });

  it("valida solicitudes de acceso inválidas y límites de PDF", () => {
    expect(Object.keys(validarSolicitudAcceso({},null))).toEqual(expect.arrayContaining(["nombre","apellido","rut","telefono","correo","usuario","motivo","cv"]));
    const datos={...persona,apellido:"Ficticia",usuario:"anaf",motivo:"Solicitud de prueba."};
    expect(validarSolicitudAcceso({...datos,rut:"xxx",telefono:"1",correo:"x",usuario:"dos palabras",motivo:"x"},pdf)).toMatchObject({
      rut:expect.any(String),telefono:expect.any(String),correo:expect.any(String),usuario:expect.any(String),motivo:expect.any(String)
    });
    expect(validarSolicitudAcceso(datos,{...pdf,size:10*1024*1024+1}).cv).toContain("10 MB");
    expect(validarSolicitudAcceso(datos,{name:"cv.doc",type:"application/msword",size:100}).cv).toContain("PDF");
  });
});
