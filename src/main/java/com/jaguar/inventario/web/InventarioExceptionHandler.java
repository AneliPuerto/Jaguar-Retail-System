package com.jaguar.inventario.web;

import com.jaguar.db.BaseDatosException;
import com.jaguar.seguridad.AccesoDenegadoException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

/**
 * Convierte los errores del inventario en respuestas {@code {"mensaje": "..."}} que la interfaz muestra tal cual.
 * Solo aplica a {@link InventarioController} y tiene prioridad sobre el manejador global del POS.
 */
@RestControllerAdvice(assignableTypes = InventarioController.class)
@Order(Ordered.HIGHEST_PRECEDENCE)
public class InventarioExceptionHandler {

    static final String ERROR_BASE_DATOS =
            "No se pudo completar la operación con el servidor central. No se guardó ningún cambio; intenta nuevamente.";
    static final String ERROR_FORMATO =
            "Los datos enviados no tienen el formato correcto. Revisa que los importes y cantidades sean números.";

    private static final Logger LOG = LoggerFactory.getLogger(InventarioExceptionHandler.class);

    @ExceptionHandler(AccesoDenegadoException.class)
    public ResponseEntity<ApiError> accesoDenegado(AccesoDenegadoException ex) {
        return respuesta(HttpStatus.FORBIDDEN, ex.getMessage());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiError> datosInvalidos(IllegalArgumentException ex) {
        return respuesta(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<ApiError> conflicto(IllegalStateException ex) {
        return respuesta(HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> formatoInvalido(HttpMessageNotReadableException ex) {
        return respuesta(HttpStatus.BAD_REQUEST, ERROR_FORMATO);
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ApiError> estado(ResponseStatusException ex) {
        return respuesta(HttpStatus.valueOf(ex.getStatusCode().value()), ex.getReason());
    }

    /** Sin detalles internos para el cliente; el detalle queda en el log del servidor. */
    @ExceptionHandler(BaseDatosException.class)
    public ResponseEntity<ApiError> baseDatos(BaseDatosException ex) {
        LOG.error("Error de base de datos en inventario", ex);
        return respuesta(HttpStatus.SERVICE_UNAVAILABLE, ERROR_BASE_DATOS);
    }

    private static ResponseEntity<ApiError> respuesta(HttpStatus estado, String mensaje) {
        return ResponseEntity.status(estado).body(new ApiError(mensaje));
    }

    public record ApiError(String mensaje) { }
}
