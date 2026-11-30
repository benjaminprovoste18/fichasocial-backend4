package cl.duoc.fichasocial.exception;

import cl.duoc.fichasocial.dto.ErrorDTO;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.List;

// Convierte las excepciones en respuestas JSON con el codigo HTTP que corresponde.
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(RecursoNoEncontradoException.class)
    public ResponseEntity<ErrorDTO> noEncontrado(RecursoNoEncontradoException e, HttpServletRequest req) {
        return armar(HttpStatus.NOT_FOUND, e.getMessage(), List.of(), req);
    }

    @ExceptionHandler(ReglaNegocioException.class)
    public ResponseEntity<ErrorDTO> reglaNegocio(ReglaNegocioException e, HttpServletRequest req) {
        return armar(HttpStatus.BAD_REQUEST, e.getMessage(), List.of(), req);
    }

    @ExceptionHandler(ConflictoException.class)
    public ResponseEntity<ErrorDTO> conflicto(ConflictoException e, HttpServletRequest req) {
        return armar(HttpStatus.CONFLICT, e.getMessage(), List.of(), req);
    }

    @ExceptionHandler(NoAutorizadoException.class)
    public ResponseEntity<ErrorDTO> noAutorizado(NoAutorizadoException e, HttpServletRequest req) {
        return armar(HttpStatus.UNAUTHORIZED, e.getMessage(), List.of(), req);
    }

    // Errores de @Valid: se juntan todos los mensajes para mostrarlos en el formulario
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorDTO> validacion(MethodArgumentNotValidException e, HttpServletRequest req) {
        List<String> detalles = e.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .toList();
        return armar(HttpStatus.BAD_REQUEST, "Hay datos inválidos en la solicitud", detalles, req);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorDTO> jsonMalo(HttpMessageNotReadableException e, HttpServletRequest req) {
        return armar(HttpStatus.BAD_REQUEST, "El cuerpo de la solicitud no es un JSON válido o tiene un valor no permitido",
                List.of(), req);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorDTO> tipoMalo(MethodArgumentTypeMismatchException e, HttpServletRequest req) {
        return armar(HttpStatus.BAD_REQUEST, "El parámetro '" + e.getName() + "' no tiene un valor válido",
                List.of(), req);
    }

    // @PreAuthorize lanza esta excepcion cuando el rol no alcanza
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorDTO> accesoDenegado(AccessDeniedException e, HttpServletRequest req) {
        return armar(HttpStatus.FORBIDDEN, "No tienes permisos para realizar esta acción", List.of(), req);
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ErrorDTO> sinSesion(AuthenticationException e, HttpServletRequest req) {
        return armar(HttpStatus.UNAUTHORIZED, "Debes iniciar sesión", List.of(), req);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorDTO> general(Exception e, HttpServletRequest req) {
        // errores propios de Spring MVC (ruta que no existe, metodo no permitido, etc.)
        if (e instanceof ErrorResponse errorSpring) {
            HttpStatus estado = HttpStatus.valueOf(errorSpring.getStatusCode().value());
            return armar(estado, e.getMessage(), List.of(), req);
        }
        log.error("Error no controlado en {}", req.getRequestURI(), e);
        return armar(HttpStatus.INTERNAL_SERVER_ERROR, "Ocurrió un error inesperado en el servidor", List.of(), req);
    }

    private ResponseEntity<ErrorDTO> armar(HttpStatus estado, String mensaje, List<String> detalles,
                                           HttpServletRequest req) {
        ErrorDTO cuerpo = new ErrorDTO(estado.value(), estado.getReasonPhrase(), mensaje, detalles, req.getRequestURI());
        return ResponseEntity.status(estado).body(cuerpo);
    }
}
