package cl.aquachile.backend.common.exception;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.core.MethodParameter;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class ValidacionesHttpEftTest {
    static class Datos { public String getCorreo(){ return ""; } }
    static void recibir(Datos datos) {}
    @Test void convierteErroresDeBeanValidation() throws Exception {
        var binding = new BeanPropertyBindingResult(new Datos(), "datos");
        binding.addError(new FieldError("datos", "correo", "Correo incorrecto"));
        binding.addError(new FieldError("datos", "nombre", null));
        var parametro = new MethodParameter(ValidacionesHttpEftTest.class.getDeclaredMethod("recibir", Datos.class), 0);
        var ex = new MethodArgumentNotValidException(parametro, binding);
        var respuesta = new GlobalExceptionHandler().validation(ex, new MockHttpServletRequest("POST","/api/prueba"));
        assertEquals(400, respuesta.getStatusCode().value());
        var body = Objects.requireNonNull(respuesta.getBody());
        assertEquals("Revisa los campos indicados",body.get("message"));
        assertEquals("/api/prueba",body.get("path"));
        assertEquals(400,body.get("status"));
        assertNotNull(body.get("timestamp"));
        assertEquals(List.of(Map.of("field","correo","message","Correo incorrecto"), Map.of("field","nombre","message","Valor inválido")),body.get("errors"));
    }
    @Test void convierteErroresPorCampoSinExponerDetallesInternos() {
        var respuesta = new GlobalExceptionHandler().campos(new ValidacionCamposException(Map.of("cv","PDF obligatorio")),
                new MockHttpServletRequest("POST","/api/publico/postulaciones"));
        assertEquals(400,respuesta.getStatusCode().value());
        var body = Objects.requireNonNull(respuesta.getBody());
        assertEquals("Revisa los campos indicados",body.get("message"));
        assertEquals("/api/publico/postulaciones",body.get("path"));
        assertEquals(List.of(Map.of("field","cv","message","PDF obligatorio")),body.get("errors"));
        assertNotNull(body.get("timestamp"));
    }
}
