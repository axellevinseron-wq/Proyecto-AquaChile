import { useLocation } from "react-router-dom";
import logoCorporativo from '../assets/logo-aquachile.png';
import Icon from "./Icon";
import { FechaHora } from "./Reloj";

function AppNavbar({ sidebarAbierto, onToggleSidebar, opciones = {} }) {
  const { pathname } = useLocation();
  const secciones = { inicio: "Inicio", indicadores: "Indicadores", candidatos: "Candidatos y solicitudes", solicitudes: "Solicitudes de evaluación", "evaluacion-cv": "Evaluación de CV con IA", ofertas: "Ofertas laborales", cuentas: "Solicitudes de acceso", usuarios: "Usuarios y permisos", perfil: "Mi perfil", opciones: "Opciones", kanban: "Tablero Kanban" };
  const seccion = secciones[pathname.split("/")[1]] || "";
  return (
    <header className="main-header">
      {/* Botón hamburguesa a la izquierda de la barra: abre y cierra el menú lateral */}
      <button
        type="button"
        className="topbar-item topbar-toggle"
        onClick={onToggleSidebar}
        aria-label="Abrir o cerrar menú lateral"
        aria-expanded={sidebarAbierto}
        aria-controls="menu-lateral"
      >
        <Icon nombre="menu" size={22} />
      </button>
      <span className="ac-topbar-section" title={seccion}>{seccion}</span>
      <FechaHora className="topbar-fechahora" estilo={opciones.relojEstilo} formato={opciones.relojFormato} />
      <nav className="main-header__nav" aria-label="Barra superior">
        <span className="topbar-item topbar-marca"><img src={logoCorporativo} alt="AquaChile" /></span>
      </nav>
    </header>
  );
}

export default AppNavbar;
