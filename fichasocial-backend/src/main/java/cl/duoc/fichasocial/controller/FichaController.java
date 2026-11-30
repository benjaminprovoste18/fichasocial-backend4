package cl.duoc.fichasocial.controller;

import cl.duoc.fichasocial.dto.FichaDTO;
import cl.duoc.fichasocial.service.FichaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/v1/fichas")
@Tag(name = "2. Fichas v1", description = "CRUD completo de las fichas sociales")
public class FichaController {

    private final FichaService fichaService;

    public FichaController(FichaService fichaService) {
        this.fichaService = fichaService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'FUNCIONARIO')")
    @Operation(summary = "Listar todas las fichas (completas)",
            description = "Devuelve cada ficha con su grupo familiar, bienes, deudas, beneficios y documentos.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Lista de fichas"),
            @ApiResponse(responseCode = "401", description = "Sin sesión"),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso (ciudadano)")
    })
    public List<FichaDTO> listar() {
        return fichaService.listar();
    }

    @GetMapping("/{rut}")
    @SecurityRequirements
    @Operation(summary = "Consultar una ficha por RUT",
            description = "Endpoint público: es la consulta que hace cualquier persona desde el formulario. Acepta el RUT con o sin puntos.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Ficha encontrada"),
            @ApiResponse(responseCode = "404", description = "No existe una ficha con ese RUT")
    })
    public FichaDTO buscar(@Parameter(example = "11111111-1") @PathVariable("rut") String rut) {
        return fichaService.buscarPorRut(rut);
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Crear una ficha",
            description = "Valida el RUT con módulo 11, que no exista, que la región exista y que la defunción sea posterior al nacimiento.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Ficha creada"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos"),
            @ApiResponse(responseCode = "403", description = "Solo el administrador puede crear"),
            @ApiResponse(responseCode = "409", description = "Ya existe una ficha con ese RUT")
    })
    public ResponseEntity<FichaDTO> crear(@Valid @RequestBody FichaDTO ficha) {
        FichaDTO creada = fichaService.crear(ficha);
        URI ubicacion = ServletUriComponentsBuilder.fromCurrentRequest().path("/{rut}").buildAndExpand(creada.id()).toUri();
        return ResponseEntity.created(ubicacion).body(creada);
    }

    @PutMapping("/{rut}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Actualizar una ficha", description = "Reemplaza todos los datos de la ficha (el RUT no cambia).")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Ficha actualizada"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos"),
            @ApiResponse(responseCode = "403", description = "Solo el administrador puede editar"),
            @ApiResponse(responseCode = "404", description = "No existe la ficha")
    })
    public FichaDTO actualizar(@PathVariable("rut") String rut, @Valid @RequestBody FichaDTO ficha) {
        return fichaService.actualizar(rut, ficha);
    }

    @DeleteMapping("/{rut}")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Eliminar una ficha", description = "No deja eliminar si la ficha tiene solicitudes pendientes o en revisión.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Ficha eliminada"),
            @ApiResponse(responseCode = "403", description = "Solo el administrador puede eliminar"),
            @ApiResponse(responseCode = "404", description = "No existe la ficha"),
            @ApiResponse(responseCode = "409", description = "Tiene solicitudes en curso")
    })
    public void eliminar(@PathVariable("rut") String rut) {
        fichaService.eliminar(rut);
    }
}
