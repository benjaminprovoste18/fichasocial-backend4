package cl.duoc.fichasocial.service;

import cl.duoc.fichasocial.dto.RegionDTO;
import cl.duoc.fichasocial.exception.ConflictoException;
import cl.duoc.fichasocial.exception.RecursoNoEncontradoException;
import cl.duoc.fichasocial.model.Region;
import cl.duoc.fichasocial.repository.FichaRepository;
import cl.duoc.fichasocial.repository.RegionRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class RegionService {

    private final RegionRepository regionRepository;
    private final FichaRepository fichaRepository;

    public RegionService(RegionRepository regionRepository, FichaRepository fichaRepository) {
        this.regionRepository = regionRepository;
        this.fichaRepository = fichaRepository;
    }

    @Transactional(readOnly = true)
    public List<RegionDTO> listar() {
        return regionRepository.findAll(Sort.by("id")).stream().map(Mapeador::aDTO).toList();
    }

    @Transactional(readOnly = true)
    public RegionDTO buscar(Long id) {
        return Mapeador.aDTO(obtener(id));
    }

    @Transactional
    public RegionDTO crear(RegionDTO dto) {
        String nombre = dto.nombre().trim();
        if (regionRepository.existsByNombreIgnoreCase(nombre)) {
            throw new ConflictoException("Ya existe la región " + nombre);
        }
        return Mapeador.aDTO(regionRepository.save(new Region(nombre)));
    }

    @Transactional
    public RegionDTO actualizar(Long id, RegionDTO dto) {
        Region region = obtener(id);
        String nombre = dto.nombre().trim();
        regionRepository.findByNombreIgnoreCase(nombre)
                .filter(otra -> !otra.getId().equals(id))
                .ifPresent(otra -> {
                    throw new ConflictoException("Ya existe la región " + nombre);
                });
        region.setNombre(nombre);
        return Mapeador.aDTO(region);
    }

    @Transactional
    public void eliminar(Long id) {
        Region region = obtener(id);
        // Regla: no se borra una region que todavia tiene fichas
        if (fichaRepository.existsByRegion(region)) {
            throw new ConflictoException("No se puede eliminar la región porque tiene fichas asociadas");
        }
        regionRepository.delete(region);
    }

    private Region obtener(Long id) {
        return regionRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la región con id " + id));
    }
}
