package cl.duoc.fichasocial.controller;

import cl.duoc.fichasocial.dto.RegionDTO;
import cl.duoc.fichasocial.service.RegionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/regiones")
@Tag(name = "4. Regiones", description = "Regiones de Chile (equivale a las categorías)")
public class RegionController {

    private final RegionService regionService;

    public RegionController(RegionService regionService) {
        this.regionService = regionService;
    }

    @GetMapping
    @SecurityRequirements
    @Operation(summary = "Listar regiones", description = "Público. Se usa para llenar el select del formulario de fichas.")
    @ApiResponse(responseCode = "200", description = "Lista de regiones")
    public List<RegionDTO> listar() {
        return regionService.listar();
    }

    @GetMapping("/{id}")
    @SecurityRequirements
    @Operation(summary = "Ver una región")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Región encontrada"),
            @ApiResponse(responseCode = "404", description = "No existe")
    })
    public RegionDTO buscar(@PathVariable("id") Long id) {
        return regionService.buscar(id);
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Crear región")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Creada"),
            @ApiResponse(responseCode = "400", description = "Nombre vacío"),
            @ApiResponse(responseCode = "409", description = "Ya existe")
    })
    public RegionDTO crear(@Valid @RequestBody RegionDTO region) {
        return regionService.crear(region);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Renombrar región")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Actualizada"),
            @ApiResponse(responseCode = "404", description = "No existe"),
            @ApiResponse(responseCode = "409", description = "El nombre ya está usado")
    })
    public RegionDTO actualizar(@PathVariable("id") Long id, @Valid @RequestBody RegionDTO region) {
        return regionService.actualizar(id, region);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Eliminar región", description = "No deja eliminar si hay fichas en esa región.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Eliminada"),
            @ApiResponse(responseCode = "404", description = "No existe"),
            @ApiResponse(responseCode = "409", description = "Tiene fichas asociadas")
    })
    public void eliminar(@PathVariable("id") Long id) {
        regionService.eliminar(id);
    }
}
