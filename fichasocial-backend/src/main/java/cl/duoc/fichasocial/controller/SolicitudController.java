package cl.duoc.fichasocial.controller;

import cl.duoc.fichasocial.dto.CambioEstadoDTO;
import cl.duoc.fichasocial.dto.SolicitudCrearDTO;
import cl.duoc.fichasocial.dto.SolicitudDTO;
import cl.duoc.fichasocial.model.EstadoSolicitud;
import cl.duoc.fichasocial.security.UsuarioActual;
import cl.duoc.fichasocial.service.SolicitudService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/solicitudes")
@Tag(name = "5. Solicitudes", description = "Trámites que piden los ciudadanos (equivalen a las órdenes)")
public class SolicitudController {

    private final SolicitudService solicitudService;
    private final UsuarioActual usuarioActual;

    public SolicitudController(SolicitudService solicitudService, UsuarioActual usuarioActual) {
        this.solicitudService = solicitudService;
        this.usuarioActual = usuarioActual;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'FUNCIONARIO')")
    @Operation(summary = "Listar todas las solicitudes", description = "Para el personal. Se puede filtrar por estado.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Lista"),
            @ApiResponse(responseCode = "403", description = "El ciudadano no puede ver todas")
    })
    public List<SolicitudDTO> listar(@Parameter(description = "PENDIENTE, EN_REVISION, APROBADA o RECHAZADA")
                                     @RequestParam(name = "estado", required = false) EstadoSolicitud estado) {
        return solicitudService.listar(estado);
    }

    @GetMapping("/mias")
    @PreAuthorize("hasRole('CIUDADANO')")
    @Operation(summary = "Mis solicitudes", description = "Las solicitudes del ciudadano que inició sesión.")
    @ApiResponse(responseCode = "200", description = "Lista del usuario")
    public List<SolicitudDTO> mias() {
        return solicitudService.listarDe(usuarioActual.obtener());
    }

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Detalle de una solicitud", description = "El personal ve cualquiera; el ciudadano solo las suyas.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Detalle"),
            @ApiResponse(responseCode = "403", description = "Es de otra persona"),
            @ApiResponse(responseCode = "404", description = "No existe")
    })
    public SolicitudDTO buscar(@PathVariable("id") Long id) {
        return solicitudService.buscar(id, usuarioActual.obtener());
    }

    @PostMapping
    @PreAuthorize("hasRole('CIUDADANO')")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Crear solicitud", description = "El ciudadano pide un trámite sobre una ficha.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Solicitud creada en estado PENDIENTE"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos o el trámite no aplica a la ficha"),
            @ApiResponse(responseCode = "404", description = "La ficha no existe"),
            @ApiResponse(responseCode = "409", description = "Ya tiene una igual en curso")
    })
    public SolicitudDTO crear(@Valid @RequestBody SolicitudCrearDTO datos) {
        return solicitudService.crear(datos, usuarioActual.obtener());
    }

    @PatchMapping("/{id}/estado")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Cambiar estado", description = "PENDIENTE -> EN_REVISION -> APROBADA o RECHAZADA. Para rechazar se exige el motivo.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Estado actualizado"),
            @ApiResponse(responseCode = "400", description = "Cambio de estado no permitido"),
            @ApiResponse(responseCode = "403", description = "Solo el administrador"),
            @ApiResponse(responseCode = "404", description = "No existe")
    })
    public SolicitudDTO cambiarEstado(@PathVariable("id") Long id, @Valid @RequestBody CambioEstadoDTO datos) {
        return solicitudService.cambiarEstado(id, datos);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'CIUDADANO')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Eliminar o cancelar", description = "El admin elimina cualquiera; el ciudadano cancela las suyas pendientes.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Eliminada"),
            @ApiResponse(responseCode = "400", description = "Ya no está pendiente"),
            @ApiResponse(responseCode = "403", description = "Es de otra persona"),
            @ApiResponse(responseCode = "404", description = "No existe")
    })
    public void eliminar(@PathVariable("id") Long id) {
        solicitudService.eliminar(id, usuarioActual.obtener());
    }
}
