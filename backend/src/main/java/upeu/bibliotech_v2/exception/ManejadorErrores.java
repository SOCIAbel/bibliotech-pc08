package upeu.bibliotech_v2.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.TypeMismatchException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;
import java.util.UUID;

/**
 * A10: traduce TODA condición excepcional a una respuesta HTTP con el código correcto y cuerpo
 * {"mensaje": "..."}. Los detalles internos (clase, traza, SQL) solo van al log, nunca al cliente.
 */
@RestControllerAdvice
public class ManejadorErrores {

    private static final Logger log = LoggerFactory.getLogger(ManejadorErrores.class);

    @ExceptionHandler(DatosInvalidosException.class)
    public ResponseEntity<Map<String, String>> datosInvalidos(DatosInvalidosException e) {
        return responder(HttpStatus.BAD_REQUEST, e.getMessage());
    }

    @ExceptionHandler(RecursoNoEncontradoException.class)
    public ResponseEntity<Map<String, String>> noEncontrado(RecursoNoEncontradoException e) {
        return responder(HttpStatus.NOT_FOUND, e.getMessage());
    }

    @ExceptionHandler(ReglaNegocioException.class)
    public ResponseEntity<Map<String, String>> reglaNegocio(ReglaNegocioException e) {
        return responder(HttpStatus.CONFLICT, e.getMessage());
    }

    /** JSON mal formado o con un tipo incorrecto (por ejemplo "estudianteId": "1 OR 1=1"). */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, String>> cuerpoIlegible(HttpMessageNotReadableException e) {
        return responder(HttpStatus.BAD_REQUEST, "El cuerpo de la solicitud no es un JSON válido o tiene datos de tipo incorrecto");
    }

    /** Parámetro de ruta con formato inválido (por ejemplo /api/libros/abc). */
    @ExceptionHandler(TypeMismatchException.class)
    public ResponseEntity<Map<String, String>> tipoIncorrecto(TypeMismatchException e) {
        return responder(HttpStatus.BAD_REQUEST, "Un parámetro de la solicitud tiene un formato inválido");
    }

    /** Restricción de la base de datos (por ejemplo dos registros simultáneos con el mismo DNI). */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, String>> integridad(DataIntegrityViolationException e) {
        log.warn("Violación de integridad de datos: {}", e.getMostSpecificCause().getMessage());
        return responder(HttpStatus.CONFLICT, "La operación entra en conflicto con datos ya registrados");
    }

    /**
     * Último recurso. Las excepciones propias de Spring MVC (404, 405, 415...) conservan su código;
     * cualquier otra cosa es un 500 genérico con un código de seguimiento que se busca en el log.
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, String>> inesperado(Exception e) {
        if (e instanceof ErrorResponse respuesta) {
            HttpStatusCode estado = respuesta.getStatusCode();
            return ResponseEntity.status(estado).headers(respuesta.getHeaders())
                    .body(Map.of("mensaje", mensajePara(estado)));
        }
        String codigo = UUID.randomUUID().toString().substring(0, 8);
        log.error("Error inesperado [{}]", codigo, e);
        return responder(HttpStatus.INTERNAL_SERVER_ERROR,
                "Ocurrió un error interno. Código de seguimiento: " + codigo);
    }

    private static String mensajePara(HttpStatusCode estado) {
        return switch (estado.value()) {
            case 404 -> "El recurso solicitado no existe";
            case 405 -> "Método HTTP no permitido para este recurso";
            case 415 -> "Tipo de contenido no soportado";
            default -> "La solicitud no es válida";
        };
    }

    private ResponseEntity<Map<String, String>> responder(HttpStatus estado, String mensaje) {
        return ResponseEntity.status(estado).body(Map.of("mensaje", mensaje));
    }
}
