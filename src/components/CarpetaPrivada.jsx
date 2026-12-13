import { useState, useEffect, useId } from "react";
import { apiFetch, leerSesionApi } from "../apiClient";
export default function CarpetaPrivada({ id, abrirInicialmente = false }) {
 const [carpeta,setCarpeta]=useState(null), [tipo,setTipo]=useState("INFORME"), [texto,setTexto]=useState(""), [archivo,setArchivo]=useState(null), [consentimiento,setConsentimiento]=useState(false), [error,setError]=useState(""), [ocupado,setOcupado]=useState(false), [restringido,setRestringido]=useState(false);
 const ruta=`/api/postulaciones/${encodeURIComponent(id)}/carpeta`;
 const tipoId = useId();
 useEffect(() => {
  if (!abrirInicialmente) return;
  let vigente = true;
  apiFetch(ruta).then(data => { if (vigente) setCarpeta(data); }).catch(e => { if (vigente) {setError(e.message);setRestringido(e.status===403);} });
  return () => { vigente = false; };
 }, [ruta, abrirInicialmente]);
 async function cargar(){setRestringido(false);setError("");setOcupado(true);try{setCarpeta(await apiFetch(ruta));}catch(e){setError(e.message);setRestringido(e.status===403);}finally{setOcupado(false);}}
 async function guardar(e){e.preventDefault();setError("");setOcupado(true);try{const f=new FormData();f.append("tipo",tipo);if(tipo==="INFORME"&&archivo)f.append("file",archivo);else f.append("texto",texto);f.append("consentimiento",String(consentimiento));await apiFetch(ruta,{method:"POST",body:f});setTexto("");setArchivo(null);setConsentimiento(false);e.target.reset();setCarpeta(await apiFetch(ruta));}catch(e){setError(e.message);}finally{setOcupado(false);}}
 async function descargar(d, esCv = false){try{const token=leerSesionApi()?.token;if(!token)throw new Error("Inicia sesión nuevamente");const res=await fetch(`${import.meta.env.VITE_API_URL||"http://localhost:8080"}${esCv ? `/api/postulaciones/${encodeURIComponent(id)}/cv` : `${ruta}/${d.id}`}`,{headers:{Authorization:`Bearer ${token}`}});if(!res.ok)throw new Error("No se pudo descargar el documento");const url=URL.createObjectURL(await res.blob());const a=document.createElement("a");a.href=url;a.download=d.nombre;document.body.appendChild(a);a.click();a.remove();setTimeout(()=>URL.revokeObjectURL(url),1000);}catch(e){setError(e.message);}}
 return <section className="border rounded p-3">
  {!abrirInicialmente && <button type="button" className="btn btn-outline-primary btn-sm" disabled={ocupado} onClick={cargar}>Abrir carpeta privada</button>}
  {restringido && <div role="alert" className="text-center p-3"><strong>Acceso restringido</strong><p className="text-secondary mb-0">Esta carpeta no está autorizada para tu cuenta. Contacta con el administrador.</p></div>}
  {error && !restringido && <p role="alert" className="text-danger">{error}</p>}
  {!carpeta && abrirInicialmente && !restringido && <p className="small text-secondary">{error ? <button type="button" className="btn btn-outline-primary btn-sm" onClick={cargar}>Reintentar</button> : "Cargando carpeta…"}</p>}
  {carpeta && <>
    <div className="d-flex flex-wrap gap-2 mb-3" aria-label="Tipo de documento">
      {[["INFORME","Informe psicolaboral PDF"],["ANOTACION","Anotación de entrevista"],["TRANSCRIPCION","Transcripción de entrevista"]].map(([valor,etiqueta]) => <button key={valor} type="button" aria-pressed={tipo===valor} disabled={ocupado} className={`btn btn-sm ${tipo===valor ? "btn-primary" : "btn-outline-primary"}`} onClick={()=>{setTipo(valor);setTexto("");setArchivo(null);setConsentimiento(false);setError("");}}>{etiqueta}</button>)}
    </div>
    <div className="border rounded overflow-hidden">
      <div className="d-flex flex-wrap align-items-center justify-content-between gap-2 p-3 border-bottom"><strong className="small text-break" style={{minWidth:0,flex:1}}>{carpeta.nombre}</strong>{carpeta.cv ? <button type="button" className="btn btn-outline-primary btn-sm" onClick={()=>descargar({nombre:carpeta.cvNombre || "CV"},true)}>Descargar CV</button> : <span className="small text-secondary">Sin CV</span>}</div>
      <div className="p-3">
        <form key={tipo} onSubmit={guardar}>
          <label className="form-label" htmlFor={tipoId}>{tipo==="INFORME" ? "Subir informe PDF (máximo 5 MB)" : tipo==="ANOTACION" ? "Escribir anotación" : "Escribir transcripción"}</label>
          {tipo==="INFORME" ? <input id={tipoId} aria-label="Informe PDF" className="form-control" type="file" accept=".pdf,application/pdf" required onChange={e=>setArchivo(e.target.files[0])}/> : <textarea id={tipoId} aria-label="Texto de entrevista" className="form-control" rows={5} required maxLength={50000} value={texto} onChange={e=>setTexto(e.target.value)}/>}
          {tipo==="TRANSCRIPCION" && <label className="d-block mt-2"><input type="checkbox" required checked={consentimiento} onChange={e=>setConsentimiento(e.target.checked)}/> Confirmo consentimiento para almacenar la transcripción.</label>}
          <button className="btn btn-primary mt-3" disabled={ocupado}>{ocupado ? "Guardando…" : "Guardar documento"}</button>
        </form>
        <hr/><h3 className="h6">Documentos guardados</h3>
        {carpeta.documentos.filter(d=>d.tipo===tipo).length===0 ? <p className="small text-secondary mb-0">No hay documentos de este tipo.</p> : <ul className="list-group list-group-flush">{carpeta.documentos.filter(d=>d.tipo===tipo).map(d=><li key={d.id} className="list-group-item px-0 d-flex flex-wrap justify-content-between align-items-center gap-2"><div><strong className="small">{d.nombre}</strong><div className="small text-secondary">{d.autor} · {d.fecha}</div></div><button type="button" className="btn btn-outline-primary btn-sm" onClick={()=>descargar(d)}>Descargar</button></li>)}</ul>}
      </div>
    </div>
  </>}
 </section>;
}
