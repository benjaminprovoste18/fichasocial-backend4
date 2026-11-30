package cl.duoc.fichasocial.controller;

import cl.duoc.fichasocial.dto.FichaResumenDTO;
import cl.duoc.fichasocial.service.FichaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

// Version 2 del listado: en vez de mandar la ficha completa manda un resumen
// con los totales ya calculados y permite filtrar en el servidor.
// El frontend la usa en la tabla de fichas porque pesa mucho menos.
@RestController
@RequestMapping("/api/v2/fichas")
@Tag(name = "3. Fichas v2", description = "Listado liviano con totales y filtros")
public class FichaV2Controller {

    private final FichaService fichaService;

    public FichaV2Controller(FichaService fichaService) {
        this.fichaService = fichaService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'FUNCIONARIO')")
    @Operation(summary = "Listar fichas resumidas",
            description = "Busca por nombre, RUT o comuna (sin importar tildes) y opcionalmente solo las que tienen pendientes.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Lista resumida"),
            @ApiResponse(responseCode = "401", description = "Sin sesión"),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso")
    })
    public List<FichaResumenDTO> listar(
            @Parameter(description = "Texto a buscar") @RequestParam(name = "texto", required = false) String texto,
            @Parameter(description = "Solo fichas con deudas o beneficios pendientes") @RequestParam(name = "soloPendientes", defaultValue = "false") boolean soloPendientes,
            @Parameter(description = "Nombre de la región") @RequestParam(name = "region", required = false) String region) {
        return fichaService.listarResumen(texto, soloPendientes, region);
    }
}
