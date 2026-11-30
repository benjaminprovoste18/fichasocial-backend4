package cl.duoc.fichasocial.service;

import cl.duoc.fichasocial.dto.*;
import cl.duoc.fichasocial.model.*;

// Pasa de entidades (base de datos) a DTO (lo que viaja en el JSON).
// Asi nunca se expone la entidad completa (por ejemplo, la clave del usuario).
public final class Mapeador {

    private Mapeador() {
    }

    public static FichaDTO aDTO(Ficha f) {
        return new FichaDTO(
                f.getRut(),
                f.getNombre(),
                f.getFechaNacimiento(),
                f.getFechaDefuncion(),
                f.getComuna(),
                f.getRegion().getNombre(),
                f.getEstadoCivil(),
                f.getFamilia().stream().map(x -> new FichaDTO.FamiliarDTO(x.getNombre(), x.getParentesco())).toList(),
                f.getBienes().stream().map(x -> new FichaDTO.BienDTO(x.getTipo(), x.getDescripcion(), x.getAvaluo())).toList(),
                f.getDeudas().stream().map(x -> new FichaDTO.DeudaDTO(x.getInstitucion(), x.getMonto(), x.getEstado())).toList(),
                f.getBeneficios().stream().map(x -> new FichaDTO.BeneficioDTO(x.getNombre(), x.getMonto(), x.getEstado())).toList(),
                f.getDocumentos().stream().map(x -> new FichaDTO.DocumentoDTO(x.getNombre(), x.getEstado())).toList()
        );
    }

    public static FichaResumenDTO aResumen(Ficha f) {
        return new FichaResumenDTO(
                f.getRut(),
                f.getNombre(),
                f.getComuna(),
                f.getRegion().getNombre(),
                f.getFechaDefuncion(),
                f.totalBienes(),
                f.totalDeudasPendientes(),
                f.totalBeneficiosPendientes(),
                f.tienePendientes()
        );
    }

    public static RegionDTO aDTO(Region r) {
        return new RegionDTO(r.getId(), r.getNombre());
    }

    public static UsuarioDTO aDTO(Usuario u) {
        return new UsuarioDTO(u.getId(), u.getNombre(), u.getEmail(), u.getRol(), u.isActivo(), u.getFechaCreacion());
    }

    public static SolicitudDTO aDTO(Solicitud s) {
        return new SolicitudDTO(
                s.getId(),
                s.getTipo(),
                s.getDescripcion(),
                s.getEstado(),
                s.getRespuesta(),
                s.getFechaCreacion(),
                s.getFechaActualizacion(),
                s.getFicha().getRut(),
                s.getFicha().getNombre(),
                s.getUsuario().getId(),
                s.getUsuario().getNombre(),
                s.getUsuario().getEmail()
        );
    }
}
