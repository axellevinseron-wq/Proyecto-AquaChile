package cl.aquachile.backend.common.exception;

import java.util.Map;

public class ValidacionCamposException
        extends RuntimeException {

    private final Map<String, String> errores;

    public ValidacionCamposException(
            Map<String, String> errores) {

        super(
            "Revisa los campos indicados"
        );

        this.errores = errores;
    }

    public Map<String, String> getErrores() {
        return errores;
    }
}