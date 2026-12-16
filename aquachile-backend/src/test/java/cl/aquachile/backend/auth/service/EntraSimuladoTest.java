package cl.aquachile.backend.auth.service;

import cl.aquachile.backend.auth.controller.AuthController;
import cl.aquachile.backend.auth.dto.LoginRequest;
import cl.aquachile.backend.usuario.entity.Rol;
import cl.aquachile.backend.usuario.entity.Usuario;
import cl.aquachile.backend.usuario.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.web.server.ResponseStatusException;
import java.util.Optional;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class EntraSimuladoTest {
    private final AuthenticationManager manager = mock(AuthenticationManager.class);
    private final UsuarioRepository repo = mock(UsuarioRepository.class);
    private final JwtService jwt = mock(JwtService.class);
    private final AuthService service = new AuthService(manager, repo, jwt);

    @Test
    void jefaturaConCuentaLocalActivaRecibeJwtNormal() {
        String correo = "jefatura@aquachile.cl";
        var cuenta = new Usuario(UUID.randomUUID(), "Jefatura", correo, "hash", Rol.ADMIN, true);
        when(repo.buscarPorCorreo(correo)).thenReturn(Optional.of(cuenta));
        when(jwt.generarToken(correo, Rol.ADMIN)).thenReturn("jwt-demo");
        var resultado = new AuthController(service)
                .loginEntraSimulado(new LoginRequest("JEFATURA@AQUACHILE.CL", "clave-demo"));
        assertEquals("jwt-demo", resultado.token());
        assertEquals("Bearer", resultado.tipo());
        assertEquals(Rol.ADMIN, resultado.rol());
        assertEquals(correo, resultado.correo());
        verify(manager).authenticate(argThat(a -> correo.equals(a.getPrincipal())
                && "clave-demo".equals(a.getCredentials())));
    }

    @Test
    void evaluadorConservaRolDeBaseDeDatos() {
        String correo = "evaluador@aquachile.cl";
        var cuenta = new Usuario(UUID.randomUUID(), "Evaluador", correo, "hash", Rol.EVALUADOR, true);
        when(repo.buscarPorCorreo(correo)).thenReturn(Optional.of(cuenta));
        when(jwt.generarToken(correo, Rol.EVALUADOR)).thenReturn("jwt-eval");
        assertEquals(Rol.EVALUADOR, service.loginEntraSimulado(new LoginRequest(correo, "clave")).rol());
        verify(jwt).generarToken(correo, Rol.EVALUADOR);
    }

    @Test
    void rechazaDominioAjenoYDominiosParecidosAntesDeAutenticar() {
        for (String correo : new String[]{"persona@ejemplo.cl", "a@aquachile.cl.ejemplo.cl",
                "aquachile.cl", "a@otra@aquachile.cl", "@aquachile.cl"}) {
            var fallo = assertThrows(ResponseStatusException.class,
                    () -> service.loginEntraSimulado(new LoginRequest(correo, "clave")));
            assertEquals(403, fallo.getStatusCode().value());
        }
        verifyNoInteractions(manager, repo, jwt);
    }

    @Test
    void contrasenaIncorrectaNoEmiteJwt() {
        when(manager.authenticate(any())).thenThrow(new BadCredentialsException("incorrecta"));
        var fallo = assertThrows(ResponseStatusException.class,
                () -> service.loginEntraSimulado(new LoginRequest("jefatura@aquachile.cl", "incorrecta")));
        assertEquals(401, fallo.getStatusCode().value());
        verifyNoInteractions(jwt);
    }

    @Test
    void cuentaDesactivadaNoEmiteJwt() {
        when(manager.authenticate(any())).thenThrow(new DisabledException("desactivada"));
        var fallo = assertThrows(ResponseStatusException.class,
                () -> service.loginEntraSimulado(new LoginRequest("eval@aquachile.cl", "clave")));
        assertEquals(401, fallo.getStatusCode().value());
        verifyNoInteractions(jwt);
    }

    @Test
    void cuentaDesactivadaDespuesDeAutenticarTampocoEmiteJwt() {
        String correo = "eval@aquachile.cl";
        when(repo.buscarPorCorreo(correo)).thenReturn(Optional.of(
                new Usuario(UUID.randomUUID(), "Eval", correo, "hash", Rol.EVALUADOR, false)));
        var fallo = assertThrows(ResponseStatusException.class,
                () -> service.loginEntraSimulado(new LoginRequest(correo, "clave")));
        assertEquals(401, fallo.getStatusCode().value());
        verifyNoInteractions(jwt);
    }

    @Test
    void correoCorporativoSinCuentaNoOtorgaAcceso() {
        when(repo.buscarPorCorreo("desconocido@aquachile.cl")).thenReturn(Optional.empty());
        var fallo = assertThrows(ResponseStatusException.class, () ->
                service.loginEntraSimulado(new LoginRequest("desconocido@aquachile.cl", "clave")));
        assertEquals(401, fallo.getStatusCode().value());
        verifyNoInteractions(jwt);
    }
}
