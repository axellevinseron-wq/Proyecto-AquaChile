import { beforeEach, afterEach, describe, it, expect, vi } from 'vitest';
import { render, screen, fireEvent, waitFor } from '@testing-library/react';
import { apiFetch, leerSesionApi } from '../apiClient';
import OfertasAdminPanel from './OfertasAdminPanel';
import UsuariosPanel from './UsuariosPanel';
import AccesoAdminPanel from './AccesoAdminPanel';
vi.mock('../apiClient', () => ({ apiFetch: vi.fn(), leerSesionApi: vi.fn() }));
const click = name => fireEvent.click(screen.getByRole('button', { name }));
const change = (label, value) => fireEvent.change(screen.getByLabelText(label), { target: { value } });
const submit = name => fireEvent.submit(screen.getByRole('button', { name }).closest('form'));
beforeEach(() => { vi.resetAllMocks(); leerSesionApi.mockReturnValue({ correo: 'admin@example.com', token: 'ficticio' }); });
afterEach(() => { vi.restoreAllMocks(); vi.unstubAllGlobals(); });
const oferta = { id: 1, titulo: 'Analista de Reclutamiento', categoria: 'Personas', familiaCargo: 'Personas y Cultura', ubicacion: 'Puerto Montt', modalidad: 'HIBRIDA', publicada: true, estadoGestion: 'PUBLICADA', cupos: 2, descripcion: 'Descripción de prueba', requisitos: 'Experiencia', funcionesPrincipales: 'Revisar postulaciones', beneficios: 'Capacitación', rangoSalarial: '$1.000.000' };
function ofertas() { apiFetch.mockImplementation(async (ruta, config) => config?.method === 'GET' ? (ruta.endsWith('ofertas') ? [oferta] : [{ ofertaId: 1 }]) : {}); render(<OfertasAdminPanel />); }
describe('Administración de ofertas', () => {
  it('carga y permite cancelar edición', async () => { ofertas(); await screen.findByText(oferta.titulo); click('Editar'); expect(screen.getByLabelText('Modalidad')).toHaveValue('Híbrida'); click('Cancelar'); expect(screen.queryByLabelText('Cargo')).not.toBeInTheDocument(); });
  it('crea una oferta con datos transformados', async () => {
    ofertas(); await screen.findByText(oferta.titulo); click('Nueva oferta');
    change('Área','Operaciones'); change('Cargo','Analista de Logística'); change('Ubicación','Chiloé');
    change('Modalidad','Remota'); change('Descripción','Descripción ficticia');
    change('Funciones principales','Coordinar procesos'); change('Requisitos','Experiencia');
    change('Beneficios','Capacitación'); change('Remuneración o rango salarial','$1.000.000');
    change('Estado','Cerrada'); change('Motivo de cierre','DECISION_ADMINISTRATIVA');
    submit('Guardar oferta');
    expect(await screen.findByText('Oferta creada correctamente.')).toBeInTheDocument();
    const llamada=apiFetch.mock.calls.find(([ruta,c])=>ruta==='/api/ofertas' && c.method==='POST');
    expect(llamada).toBeDefined();
    expect(JSON.parse(llamada[1].body)).toMatchObject({
      titulo:'Analista de Logística', categoria:'Operaciones', familiaCargo:'Logística y Distribución',
      modalidad:'REMOTA', publicada:false, estadoGestion:'CERRADA', motivoCierre:'DECISION_ADMINISTRATIVA',
    });
  });
  it('edita y cierra una oferta', async () => {
    ofertas(); await screen.findByText(oferta.titulo); click('Editar');
    change('Cargo','Psicólogo Organizacional'); submit('Guardar oferta');
    await screen.findByText('Oferta actualizada correctamente.');
    expect(apiFetch).toHaveBeenCalledWith('/api/ofertas/1', expect.objectContaining({
      method:'PUT', body:expect.stringContaining('Psicólogo Organizacional'),
    }));
    click('Cerrar'); change('Motivo de cierre','DECISION_ADMINISTRATIVA'); submit('Guardar oferta');
    await screen.findByText('Oferta actualizada correctamente.');
    const cierres=apiFetch.mock.calls.filter(([ruta,c])=>ruta==='/api/ofertas/1' && c.method==='PUT');
    expect(JSON.parse(cierres.at(-1)[1].body)).toMatchObject({
      estadoGestion:'CERRADA', publicada:false, motivoCierre:'DECISION_ADMINISTRATIVA',
    });
  });
  it('informa error al cargar', async () => { apiFetch.mockRejectedValue(new Error('Sin conexión')); render(<OfertasAdminPanel/>); expect(await screen.findByRole('alert')).toHaveTextContent('Sin conexión'); });
  it('informa error al guardar', async () => { ofertas(); await screen.findByText(oferta.titulo); click('Editar'); apiFetch.mockRejectedValueOnce(new Error('No autorizado')); submit('Guardar oferta'); expect(await screen.findByRole('alert')).toHaveTextContent('No autorizado'); });
});
const usuario={id:2,nombre:'Evaluador ficticio',correo:'evaluador@example.com',rol:'EVALUADOR',activo:true};
function usuarios() { apiFetch.mockResolvedValue([usuario,{id:1,nombre:'Admin ficticio',correo:'admin@example.com',rol:'ADMIN',activo:true}]); render(<UsuariosPanel/>); }
describe('Usuarios y permisos',()=>{
  it('filtra y protege la cuenta propia',async()=>{ usuarios(); await screen.findByText(usuario.nombre); change('Buscar usuario','admin'); click(/Admin ficticio/); expect(screen.getByLabelText('Nombre')).toBeDisabled(); expect(screen.getByRole('button',{name:'Guardar cambios'})).toBeDisabled(); change('Buscar usuario','inexistente'); expect(screen.getByText('No hay usuarios que coincidan.')).toBeInTheDocument(); });
  it('actualiza datos y rol',async()=>{ usuarios(); await screen.findByText(usuario.nombre); click(/Evaluador ficticio/); change('Nombre','Nombre nuevo'); change('Correo electrónico','nuevo@example.com'); change('Rol y permisos','ANALISTA_RECLUTAMIENTO'); apiFetch.mockResolvedValueOnce({...usuario,nombre:'Nombre nuevo',correo:'nuevo@example.com',rol:'ANALISTA_RECLUTAMIENTO'}); submit('Guardar cambios'); await screen.findByText('Nombre nuevo'); expect(apiFetch).toHaveBeenCalledWith('/api/usuarios/2',{method:'PUT',body:JSON.stringify({nombre:'Nombre nuevo',correo:'nuevo@example.com',rol:'ANALISTA_RECLUTAMIENTO'})}); });
  it('desactiva y activa con confirmación',async()=>{ usuarios(); await screen.findByText(usuario.nombre); click(/Evaluador ficticio/); const confirmar=vi.spyOn(window,'confirm').mockReturnValue(false); click('Desactivar cuenta'); expect(apiFetch).toHaveBeenCalledTimes(1); confirmar.mockReturnValue(true); apiFetch.mockResolvedValueOnce({...usuario,activo:false}); click('Desactivar cuenta'); await screen.findByRole('button',{name:'Activar cuenta'}); apiFetch.mockResolvedValueOnce(usuario); click('Activar cuenta'); await screen.findByRole('button',{name:'Desactivar cuenta'}); expect(apiFetch).toHaveBeenCalledTimes(3); });
  it('muestra error de guardado y permite actualizar lista',async()=>{ usuarios(); await screen.findByText(usuario.nombre); click(/Evaluador ficticio/); apiFetch.mockRejectedValueOnce(new Error('Duplicado')); submit('Guardar cambios'); expect(await screen.findByRole('alert')).toHaveTextContent('Duplicado'); click('Actualizar lista'); await waitFor(()=>expect(screen.queryByRole('alert')).not.toBeInTheDocument()); });
  it('rechaza respuesta inválida',async()=>{ apiFetch.mockResolvedValue({}); render(<UsuariosPanel/>); expect(await screen.findByRole('alert')).toHaveTextContent('lista de usuarios'); });
});
const solicitud={id:3,nombre:'Ana',apellido:'Ficticia',usuarioSolicitado:'ana',correo:'ana@example.com',rut:'12345678-5',telefono:'912345678',motivo:'Prueba',estado:'PENDIENTE',cvNombre:'cv.pdf',fechaCreacion:'2026-01-01T12:00:00'};
function acceso(){apiFetch.mockResolvedValue([solicitud]);render(<AccesoAdminPanel/>);}
describe('Administración de acceso',()=>{
  it('filtra y selecciona solicitudes',async()=>{ acceso(); await screen.findByRole('heading',{name:'Ana Ficticia'}); click(/Ana Ficticia/); change('Buscar solicitudes','@ana'); expect(screen.getByRole('heading',{name:'Ana Ficticia'})).toBeInTheDocument(); change('Filtrar por estado','RECHAZADA'); expect(screen.getByText('No hay solicitudes que mostrar.')).toBeInTheDocument(); });
  it('aprueba y muestra credenciales temporales',async()=>{ acceso(); await screen.findByRole('heading',{name:'Ana Ficticia'}); vi.spyOn(window,'confirm').mockReturnValue(true); change('Crear cuenta real y aprobar solicitud','ANALISTA_RECLUTAMIENTO'); apiFetch.mockResolvedValueOnce({correo:'ana@example.com',passwordTemporal:'Temporal-ficticia'}).mockResolvedValueOnce([{...solicitud,estado:'ACEPTADA'}]); click('Aprobar y crear cuenta'); expect(await screen.findByText('Temporal-ficticia')).toBeInTheDocument(); click('Ocultar'); expect(screen.queryByText('Temporal-ficticia')).not.toBeInTheDocument(); });
  it('rechaza y guarda comentario',async()=>{ acceso(); await screen.findByRole('heading',{name:'Ana Ficticia'}); apiFetch.mockResolvedValueOnce({}).mockResolvedValueOnce([{...solicitud,estado:'RECHAZADA'}]); click('Rechazada'); await waitFor(()=>expect(screen.getByRole('button',{name:'Rechazada'})).toBeDisabled()); change('Actualizar comentario','Respuesta ficticia'); apiFetch.mockResolvedValueOnce({}).mockResolvedValueOnce([{...solicitud,estado:'RECHAZADA',comentarioAdministrador:'Respuesta ficticia'}]); submit('Guardar comentario'); expect(await screen.findByText('Respuesta ficticia')).toBeInTheDocument(); });
  it('informa error de descarga',async()=>{ acceso(); await screen.findByRole('heading',{name:'Ana Ficticia'}); vi.stubGlobal('fetch',vi.fn().mockResolvedValue({ok:false,status:403})); click('Descargar CV (PDF)'); expect(await screen.findByRole('alert')).toHaveTextContent('HTTP 403'); });
  it('informa error de carga',async()=>{ apiFetch.mockRejectedValue(new Error('Sin acceso')); render(<AccesoAdminPanel/>); expect(await screen.findByRole('alert')).toHaveTextContent('Sin acceso'); });
});
