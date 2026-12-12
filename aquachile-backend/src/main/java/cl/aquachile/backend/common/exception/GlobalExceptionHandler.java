package cl.aquachile.backend.common.exception;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.http.*;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.*;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, Object>> status(
            ResponseStatusException ex,
            HttpServletRequest request) {

        Map<String, Object> body =
                new LinkedHashMap<>();

        body.put(
                "timestamp",
                Instant.now().toString()
        );

        body.put(
                "status",
                ex.getStatusCode().value()
        );

        body.put(
                "message",
                Objects.toString(
                        ex.getReason(),
                        "Ocurrió un error"
                )
        );

        body.put(
                "path",
                request.getRequestURI()
        );

        return ResponseEntity
                .status(ex.getStatusCode())
                .body(body);
    }


    @ExceptionHandler(
            MethodArgumentNotValidException.class
    )
    public ResponseEntity<Map<String, Object>> validation(
            MethodArgumentNotValidException ex,
            HttpServletRequest request) {

        Map<String, Object> body =
                new LinkedHashMap<>();

        body.put(
                "timestamp",
                Instant.now().toString()
        );

        body.put(
                "status",
                400
        );

        body.put(
                "message",
                "Revisa los campos indicados"
        );

        body.put(
                "path",
                request.getRequestURI()
        );

        body.put(
                "errors",
                ex.getBindingResult()
                        .getFieldErrors()
                        .stream()
                        .map(error ->
                                Map.of(
                                        "field",
                                        error.getField(),

                                        "message",
                                        Objects.toString(
                                                error.getDefaultMessage(),
                                                "Valor inválido"
                                        )
                                )
                        )
                        .toList()
        );

        return ResponseEntity
                .badRequest()
                .body(body);
    }


    @ExceptionHandler(
            ValidacionCamposException.class
    )
    public ResponseEntity<Map<String, Object>> campos(
            ValidacionCamposException ex,
            HttpServletRequest request) {

        Map<String, Object> body =
                new LinkedHashMap<>();

        body.put(
                "timestamp",
                Instant.now().toString()
        );

        body.put(
                "status",
                400
        );

        body.put(
                "message",
                "Revisa los campos indicados"
        );

        body.put(
                "path",
                request.getRequestURI()
        );

        body.put(
                "errors",
                ex.getErrores()
                        .entrySet()
                        .stream()
                        .map(error ->
                                Map.of(
                                        "field",
                                        error.getKey(),
                                        "message",
                                        error.getValue()
                                )
                        )
                        .toList()
        );

        return ResponseEntity
                .badRequest()
                .body(body);
    }
}