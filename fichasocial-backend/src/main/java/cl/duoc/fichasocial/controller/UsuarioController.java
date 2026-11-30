package cl.duoc.fichasocial.controller;

import cl.duoc.fichasocial.dto.UsuarioDTO;
import cl.duoc.fichasocial.dto.UsuarioFormDTO;
import cl.duoc.fichasocial.security.UsuarioActual;
import cl.duoc.fichasocial.service.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/usuarios")
@PreAuthorize("hasRole('ADMIN')") // todo este controlador es solo para el administrador
@Tag(name = "6. Usuarios", description = "Administración de usuarios y roles (solo ADMIN)")
public class UsuarioController {

    private final UsuarioService usuarioService;
    private final UsuarioActual usuarioActual;

    public UsuarioController(UsuarioService usuarioService, UsuarioActual usuarioActual) {
        this.usuarioService = usuarioService;
        this.usuarioActual = usuarioActual;
    }

    @GetMapping
    @Operation(summary = "Listar usuarios")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Lista"),
            @ApiResponse(responseCode = "403", description = "No es administrador")
    })
    public List<UsuarioDTO> listar() {
        return usuarioService.listar();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Ver un usuario")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Usuario"),
            @ApiResponse(responseCode = "404", description = "No existe")
    })
    public UsuarioDTO buscar(@PathVariable("id") Long id) {
        return usuarioService.buscar(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Crear usuario", description = "El admin puede crear usuarios de cualquier rol.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Creado"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos o clave débil"),
            @ApiResponse(responseCode = "409", description = "Correo repetido")
    })
    public UsuarioDTO crear(@Valid @RequestBody UsuarioFormDTO datos) {
        return usuarioService.crear(datos);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Editar usuario", description = "Si la clave viene vacía se mantiene. No deja el sistema sin administradores.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Actualizado"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos"),
            @ApiResponse(responseCode = "404", description = "No existe"),
            @ApiResponse(responseCode = "409", description = "Correo repetido o sería el último admin")
    })
    public UsuarioDTO actualizar(@PathVariable("id") Long id, @Valid @RequestBody UsuarioFormDTO datos) {
        return usuarioService.actualizar(id, datos, usuarioActual.obtener());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Eliminar usuario", description = "Borra también sus solicitudes y sesiones.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Eliminado"),
            @ApiResponse(responseCode = "400", description = "Intentó eliminarse a sí mismo"),
            @ApiResponse(responseCode = "404", description = "No existe"),
            @ApiResponse(responseCode = "409", description = "Es el último administrador")
    })
    public void eliminar(@PathVariable("id") Long id) {
        usuarioService.eliminar(id, usuarioActual.obtener());
    }
}
