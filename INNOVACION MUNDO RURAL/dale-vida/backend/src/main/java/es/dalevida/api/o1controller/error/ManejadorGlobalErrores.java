package es.dalevida.api.o1controller.error;

import es.dalevida.api.o4repository.exceptions.NonexistentEntityException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Convierte cualquier error en una respuesta en formato estándar RFC 9457
 * ({@code application/problem+json}).
 *
 * <ul>
 *   <li>Errores de entrada (parámetro que falta, fuera de rango, tipo incorrecto): 400.
 *       Los gestiona la clase padre {@link ResponseEntityExceptionHandler}.</li>
 *   <li>{@link NonexistentEntityException}: 404, siempre con el mismo mensaje.</li>
 *   <li>Cualquier otra cosa: 500 genérico. La traza va al log del servidor, <b>nunca</b>
 *       al cliente (no revelamos tablas, librerías ni versiones).</li>
 * </ul>
 */
@RestControllerAdvice
public class ManejadorGlobalErrores extends ResponseEntityExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(ManejadorGlobalErrores.class);

    @ExceptionHandler(NonexistentEntityException.class)
    ProblemDetail noEncontrado() {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(
                HttpStatus.NOT_FOUND, "El recurso solicitado no existe.");
        problema.setProperty("codigo", "RECURSO_NO_ENCONTRADO");
        return problema;
    }

    @ExceptionHandler(Exception.class)
    ProblemDetail inesperado(Exception ex) {
        LOG.error("Error no controlado", ex);
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(
                HttpStatus.INTERNAL_SERVER_ERROR, "Error interno.");
        problema.setProperty("codigo", "ERROR_INTERNO");
        return problema;
    }
}
