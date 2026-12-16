import { useEffect, useState, useRef } from "react";
import { createPortal } from "react-dom";
import { apiFetch } from "../apiClient";

const ETIQUETAS = {
  CREACION: "Creación", ESTADO: "Cambio de estado", ASIGNACION: "Asignación",
  OBSERVACIONES: "Observaciones", POSTULACION: "Postulación", FECHA_SOLICITUD: "Fecha de solicitud",
  FECHA_EVALUACION: "Fecha de evaluación", PLAZO: "Fecha límite", ELIMINACION: "Eliminación",
  ENTREVISTA_AGENDADA: "Entrevista agendada", ENTREVISTA_REPROGRAMADA: "Entrevista reprogramada",
};
function fechaLocal(fecha) {
  const d = new Date(fecha);
  return Number.isNaN(d.getTime()) ? "Sin fecha" : d.toLocaleString("es-CL", { timeZone: "America/Santiago", dateStyle: "short", timeStyle: "short" });
}

export default function HistorialSolicitudes({ id, global = false }) {
  const [eventos, setEventos] = useState(null);
  const [error, setError] = useState("");
  const [version, setVersion] = useState(0);
  useEffect(() => {
    let vigente = true;
    const ruta = global ? "/api/solicitudes/historial" : `/api/solicitudes/${encodeURIComponent(id)}/historial`;
    apiFetch(ruta).then(datos => {
      if (!Array.isArray(datos)) throw new Error("Formato de historial inválido.");
      if (vigente) { setEventos(datos); setError(""); }
    }).catch(e => { if (vigente) { setEventos(null); setError(e.message || "No se pudo cargar el historial."); } });
    return () => { vigente = false; };
  }, [id, global, version]);
  return <section aria-label="Historial de solicitudes">
    <div className="d-flex justify-content-end mb-2">
      <button type="button" className="btn btn-outline-primary btn-sm" onClick={() => {setEventos(null);setError("");setVersion(v=>v+1);}}>Actualizar historial</button>
    </div>
    {error ? <div role="alert" className="alert alert-danger">{error}</div> :
      eventos === null ? <p role="status">Cargando historial…</p> :
      eventos.length === 0 ? <p className="text-secondary">Todavía no hay cambios registrados. Los cambios anteriores a esta actualización no se reconstruyen.</p> :
      <div className="table-responsive" style={{maxHeight:420,overflowY:"auto"}}>
        <table className="table table-sm align-middle mb-0">
          <thead><tr><th>Fecha</th><th>Acción</th><th>Usuario</th>{global && <th>Solicitud</th>}<th>Detalle</th></tr></thead>
          <tbody>{eventos.map(e=><tr key={e.id}>
            <td className="text-nowrap">{fechaLocal(e.fecha)}</td><td>{ETIQUETAS[e.accion] || e.accion}</td>
            <td style={{overflowWrap:"anywhere"}}>{e.actor}</td>{global && <td><code style={{overflowWrap:"anywhere"}}>{e.solicitudId}</code></td>}
            <td style={{minWidth:180,overflowWrap:"anywhere"}}>{e.detalle}</td>
          </tr>)}</tbody>
        </table>
      </div>}
  </section>;
}

export function HistorialModal({ id, titulo, cerrar }) {
  const ref = useRef(null);
  useEffect(() => {
    const dialog = ref.current;
    dialog.showModal();
    return () => { if (dialog.open) dialog.close(); };
  }, []);
  return createPortal(<dialog ref={ref} aria-label="Historial de solicitud" onCancel={e=>{e.preventDefault();cerrar();}}
    style={{width:"min(950px,94vw)",maxHeight:"90vh",border:"1px solid #adb5bd",borderRadius:12,padding:0,boxShadow:"0 20px 70px #0004"}}>
    <style>{`dialog::backdrop { background: rgba(20,32,42,.55); }`}</style>
    <header className="d-flex justify-content-between align-items-center border-bottom p-3">
      <div><strong>Historial de solicitud</strong><div className="small text-secondary">{titulo}</div></div>
      <button type="button" className="btn-close" aria-label="Cerrar historial" onClick={cerrar}/>
    </header>
    <div className="p-3"><HistorialSolicitudes id={id}/></div>
  </dialog>, document.body);
}
