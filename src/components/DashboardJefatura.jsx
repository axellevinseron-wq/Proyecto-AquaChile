import { useEffect, useState } from "react";
import { apiFetch } from "../apiClient";
import HistorialSolicitudes from "./HistorialSolicitudes";
import "./DashboardJefatura.css";

const ESTADO = { PENDIENTE:"Pendiente", EN_PROCESO:"En proceso", FINALIZADA:"Finalizada", SIN_ESTADO:"Sin estado" };
const PLAZO = { VENCIDA:"Vencida", VENCE_HOY:"Vence hoy", VIGENTE:"Vigente", SIN_PLAZO:"Sin definir", FINALIZADA:"Finalizada" };
const fecha = valor => valor ? valor.slice(0,10).split("-").reverse().join("/") : "—";
const hora = valor => valor ? `${fecha(valor)} ${valor.slice(11,16)}` : "—";
function Tabla({ columnas, filas, vacio }) {
  return <div className="table-responsive ac-table-scroll" tabIndex={0}>
    <table className="table table-hover table-sm align-middle mb-0">
      <thead><tr>{columnas.map(c=><th key={c} scope="col">{c}</th>)}</tr></thead>
      <tbody>{filas.length ? filas : <tr><td colSpan={columnas.length} className="text-secondary py-3">{vacio}</td></tr>}</tbody>
    </table>
  </div>;
}
function Caja({ titulo, children }) {
  return <section className="card card-body caja caja--azul mb-3"><h2 className="h5 mb-3">{titulo}</h2>{children}</section>;
}
export default function DashboardJefatura() {
  const [datos,setDatos]=useState(null);
  const [error,setError]=useState("");
  const [version,setVersion]=useState(0);
  const [estado,setEstado]=useState("");
  const [plazo,setPlazo]=useState("");
  const [evaluador,setEvaluador]=useState("");
  const [busqueda,setBusqueda]=useState("");
  const [seccion,setSeccion]=useState("resumen");
  useEffect(()=>{
    let vigente=true;
    apiFetch("/api/dashboard/jefatura").then(r=>{
      if(!r || !Array.isArray(r.solicitudes) || !Array.isArray(r.carga) || !Array.isArray(r.entrevistas)) throw new Error("Respuesta de indicadores inválida.");
      if(vigente){setDatos(r);setError("");}
    }).catch(e=>{if(vigente){setDatos(null);setError(e.message||"No fue posible cargar los indicadores.");}});
    return ()=>{vigente=false;};
  },[version]);
  const tarjetas=datos ? [
    ["Solicitudes",datos.total,"solicitudes"],["Pendientes",datos.pendientes,"pendientes"],
    ["En proceso",datos.enProceso,"proceso"],["Finalizadas",datos.finalizadas,"finalizadas"],
    ["Vencidas",datos.vencidas,"vencidas"],["Sin plazo",datos.sinPlazo,"sin-plazo"],
    ["Sin asignar",datos.sinAsignar,"sin-asignar"],["Próximas entrevistas",datos.entrevistas.length,"entrevistas"],
  ] : [];
  const filas=datos?.solicitudes.filter(s=>(!estado||s.estado===estado)&&(!plazo||s.plazo===plazo)&&
    (!evaluador||(evaluador==="sin"?!s.evaluadorId:s.evaluadorId===evaluador))&&
    `${s.candidato} ${s.oferta} ${s.evaluador}`.toLowerCase().includes(busqueda.toLowerCase()))||[];
  return <section aria-label="Indicadores de jefatura">
    <div className="d-flex flex-wrap align-items-center justify-content-between gap-2 mb-3">
      <div><h2 className="h5 mb-0">Indicadores</h2><small className="text-secondary">{datos ? `Actualizado: ${fecha(datos.fechaConsulta)} · Jefatura · Solo lectura` : "Jefatura · Solo lectura"}</small></div>
      <button className="btn btn-outline-primary btn-sm" type="button" onClick={()=>{setDatos(null);setError("");setVersion(v=>v+1);}}>Actualizar indicadores</button>
    </div>
    {error && <div role="alert" className="alert alert-danger">{error}</div>}
    {!error&&!datos&&<p role="status">Cargando indicadores de PostgreSQL…</p>}
    {datos&&<>
      <div className="row g-3 mb-3">{tarjetas.map(([titulo,valor,tono])=><div key={titulo} className="col-6 col-xl-3"><div className={`card card-body caja h-100 jefatura-kpi jefatura-kpi--${tono}`}>
        <span className="jefatura-kpi__titulo">{titulo}</span>
        <strong className="jefatura-kpi__valor">{valor}</strong>
      </div></div>)}</div>
      {!!datos.otrosEstados&&<p className="small text-secondary">Solicitudes con otros estados: {datos.otrosEstados}</p>}

      <nav className="jefatura-secciones" aria-label="Secciones de indicadores">
        <button type="button" className="jefatura-secciones__boton" aria-pressed={seccion==="resumen"}
          onClick={()=>setSeccion("resumen")}>Resumen general</button>
        <button type="button" className="jefatura-secciones__boton" aria-pressed={seccion==="evaluador"}
          onClick={()=>setSeccion("evaluador")}>Evaluador</button>
      </nav>

      {seccion==="resumen" ? <div key="resumen" className="jefatura-vista">
        <Caja titulo="Carga por evaluador">
          <Tabla columnas={["Evaluador","Pendientes","En proceso","Finalizadas","Vencidas"]} vacio="No hay evaluadores registrados." filas={datos.carga.map(c=><tr key={c.evaluadorId}>
            <td>{c.nombre}{!c.activo&&<small className="d-block text-secondary">Inactivo</small>}</td><td>{c.pendientes}</td><td>{c.enProceso}</td><td>{c.finalizadas}</td>
            <td className={c.vencidas?"text-danger fw-semibold":""}>{c.vencidas}</td></tr>)}/>
        </Caja>
        <Caja titulo="Últimos cambios en solicitudes"><HistorialSolicitudes global/></Caja>
      </div> : <div key="evaluador" className="jefatura-vista">
        <Caja titulo="Próximas entrevistas">
          <Tabla columnas={["Candidato","Evaluador","Inicio","Estado"]} vacio="No hay entrevistas futuras registradas." filas={datos.entrevistas.map(e=><tr key={e.solicitudId}>
            <td>{e.candidato}</td><td>{e.evaluador}</td><td className="text-nowrap">{hora(e.inicio)}</td><td>{e.estado==="MEET_PENDIENTE"?"Meet pendiente":e.estado==="AGENDADA"?"Agendada":e.estado||"—"}</td></tr>)}/>
        </Caja>
        <Caja titulo="Seguimiento de plazos">
          <div className="row g-2 mb-3">
            <div className="col-12 col-lg-4"><label className="small d-block">Buscar<input className="form-control form-control-sm" value={busqueda} onChange={e=>setBusqueda(e.target.value)} placeholder="Candidato, oferta o evaluador"/></label></div>
            <div className="col-6 col-lg"><label className="small d-block">Estado<select className="form-select form-select-sm" value={estado} onChange={e=>setEstado(e.target.value)}><option value="">Todos</option>{Object.entries(ESTADO).map(([v,t])=><option key={v} value={v}>{t}</option>)}</select></label></div>
            <div className="col-6 col-lg"><label className="small d-block">Plazo<select className="form-select form-select-sm" value={plazo} onChange={e=>setPlazo(e.target.value)}><option value="">Todos</option>{Object.entries(PLAZO).map(([v,t])=><option key={v} value={v}>{t}</option>)}</select></label></div>
            <div className="col-12 col-lg"><label className="small d-block">Evaluador<select className="form-select form-select-sm" value={evaluador} onChange={e=>setEvaluador(e.target.value)}><option value="">Todos</option><option value="sin">Sin asignar</option>{datos.carga.map(c=><option key={c.evaluadorId} value={c.evaluadorId}>{c.nombre}</option>)}</select></label></div>
          </div>
          <Tabla columnas={["Candidato","Oferta","Evaluador","Estado","Solicitud","Fecha límite","Plazo"]} vacio="No hay solicitudes que coincidan con los filtros." filas={filas.map(s=><tr key={s.id}>
            <td>{s.candidato}</td><td>{s.oferta}</td><td>{s.evaluador}</td><td>{ESTADO[s.estado]||s.estado}</td><td className="text-nowrap">{fecha(s.fechaSolicitud)}</td><td className="text-nowrap">{fecha(s.fechaLimite)}</td>
            <td className={s.plazo==="VENCIDA"?"text-danger fw-semibold":s.plazo==="VENCE_HOY"?"text-warning-emphasis fw-semibold":""}>{PLAZO[s.plazo]||s.plazo}</td></tr>)}/>
          <p className="small text-secondary mt-2 mb-0">{filas.length} de {datos.total} solicitudes. Los plazos sin definir no se cuentan como vencidos.</p>
        </Caja>
      </div>}
    </>}
  </section>;
}
