package cl.duoc.fichasocial.security;

import cl.duoc.fichasocial.dto.ErrorDTO;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.List;

// Respuestas JSON para cuando el filtro de seguridad corta la peticion:
// 401 = no hay sesion (o el token vencio), 403 = hay sesion pero el rol no alcanza.
@Component
public class RespuestasSeguridad {

    private final ObjectMapper objectMapper;

    public RespuestasSeguridad(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public AuthenticationEntryPoint sinAutenticacion() {
        return (request, response, ex) -> escribir(request, response, HttpStatus.UNAUTHORIZED,
                "Debes iniciar sesión o tu sesión expiró");
    }

    public AccessDeniedHandler sinPermiso() {
        return (request, response, ex) -> escribir(request, response, HttpStatus.FORBIDDEN,
                "No tienes permisos para acceder a este recurso");
    }

    private void escribir(HttpServletRequest request, HttpServletResponse response, HttpStatus estado,
                          String mensaje) throws IOException {
        ErrorDTO error = new ErrorDTO(estado.value(), estado.getReasonPhrase(), mensaje, List.of(),
                request.getRequestURI());
        response.setStatus(estado.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        objectMapper.writeValue(response.getOutputStream(), error);
    }
}
