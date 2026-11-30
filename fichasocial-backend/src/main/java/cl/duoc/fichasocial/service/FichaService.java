package cl.duoc.fichasocial.service;

import cl.duoc.fichasocial.dto.FichaDTO;
import cl.duoc.fichasocial.dto.FichaResumenDTO;
import cl.duoc.fichasocial.exception.ConflictoException;
import cl.duoc.fichasocial.exception.RecursoNoEncontradoException;
import cl.duoc.fichasocial.exception.ReglaNegocioException;
import cl.duoc.fichasocial.model.*;
import cl.duoc.fichasocial.repository.FichaRepository;
import cl.duoc.fichasocial.repository.RegionRepository;
import cl.duoc.fichasocial.repository.SolicitudRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.util.List;

@Service
public class FichaService {

    private static final List<EstadoSolicitud> ABIERTAS = List.of(EstadoSolicitud.PENDIENTE, EstadoSolicitud.EN_REVISION);

    private final FichaRepository fichaRepository;
    private final RegionRepository regionRepository;
    private final SolicitudRepository solicitudRepository;

    public FichaService(FichaRepository fichaRepository, RegionRepository regionRepository,
                        SolicitudRepository solicitudRepository) {
        this.fichaRepository = fichaRepository;
        this.regionRepository = regionRepository;
        this.solicitudRepository = solicitudRepository;
    }

    // v1: todas las fichas completas
    @Transactional(readOnly = true)
    public List<FichaDTO> listar() {
        return fichaRepository.findAllByOrderByNombreAsc().stream().map(Mapeador::aDTO).toList();
    }

    // v2: resumen con totales y filtros hechos en el backend
    @Transactional(readOnly = true)
    public List<FichaResumenDTO> listarResumen(String texto, boolean soloPendientes, String region) {
        String busqueda = normalizar(texto).replace(".", "");
        String regionBuscada = normalizar(region);

        return fichaRepository.findAllByOrderByNombreAsc().stream()
                .filter(f -> !soloPendientes || f.tienePendientes())
                .filter(f -> regionBuscada.isEmpty() || normalizar(f.getRegion().getNombre()).equals(regionBuscada))
                .filter(f -> busqueda.isEmpty()
                        || normalizar(f.getNombre()).contains(busqueda)
                        || normalizar(f.getRut()).contains(busqueda)
                        || normalizar(f.getComuna()).contains(busqueda))
                .map(Mapeador::aResumen)
                .toList();
    }

    @Transactional(readOnly = true)
    public FichaDTO buscarPorRut(String rut) {
        return Mapeador.aDTO(obtener(rut));
    }

    @Transactional
    public FichaDTO crear(FichaDTO dto) {
        String rut = RutUtil.limpiar(dto.id());
        if (!RutUtil.esValido(rut)) {
            throw new ReglaNegocioException("El RUT " + dto.id() + " no es válido (formato o dígito verificador)");
        }
        if (fichaRepository.existsById(rut)) {
            throw new ConflictoException("Ya existe una ficha con el RUT " + rut);
        }

        Ficha ficha = new Ficha();
        ficha.setRut(rut);
        copiarDatos(dto, ficha);
        return Mapeador.aDTO(fichaRepository.save(ficha));
    }

    @Transactional
    public FichaDTO actualizar(String rut, FichaDTO dto) {
        Ficha ficha = obtener(rut);
        // el RUT es la llave, no se puede cambiar
        if (dto.id() != null && !RutUtil.limpiar(dto.id()).equals(ficha.getRut())) {
            throw new ReglaNegocioException("El RUT de la ficha no se puede modificar");
        }
        copiarDatos(dto, ficha);
        return Mapeador.aDTO(fichaRepository.save(ficha));
    }

    @Transactional
    public void eliminar(String rut) {
        Ficha ficha = obtener(rut);
        // Regla: si hay tramites en curso no se puede borrar la ficha
        if (solicitudRepository.existsByFichaAndEstadoIn(ficha, ABIERTAS)) {
            throw new ConflictoException("La ficha tiene solicitudes pendientes o en revisión. Resuélvelas antes de eliminarla");
        }
        // las solicitudes ya cerradas se borran junto con la ficha
        solicitudRepository.deleteAll(solicitudRepository.findByFicha(ficha));
        fichaRepository.delete(ficha);
    }

    public Ficha obtener(String rut) {
        String limpio = RutUtil.limpiar(rut);
        return fichaRepository.findById(limpio)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe una ficha con el RUT " + limpio));
    }

    // Copia los datos del DTO a la entidad, validando las reglas del negocio
    private void copiarDatos(FichaDTO dto, Ficha ficha) {
        if (dto.fechaDefuncion().isBefore(dto.fechaNacimiento())) {
            throw new ReglaNegocioException("La fecha de defunción no puede ser anterior a la fecha de nacimiento");
        }
        Region region = regionRepository.findByNombreIgnoreCase(dto.region().trim())
                .orElseThrow(() -> new ReglaNegocioException("La región " + dto.region() + " no existe"));

        ficha.setNombre(dto.nombre().trim());
        ficha.setFechaNacimiento(dto.fechaNacimiento());
        ficha.setFechaDefuncion(dto.fechaDefuncion());
        ficha.setComuna(dto.comuna().trim());
        ficha.setRegion(region);
        ficha.setEstadoCivil(dto.estadoCivil().trim());

        // se reemplazan las listas completas (orphanRemoval borra las filas antiguas)
        ficha.limpiarListas();
        porDefecto(dto.familia()).forEach(x -> ficha.agregarFamiliar(new Familiar(x.nombre().trim(), x.parentesco().trim())));
        porDefecto(dto.bienes()).forEach(x -> ficha.agregarBien(new Bien(x.tipo().trim(), x.descripcion().trim(), x.avaluo())));
        porDefecto(dto.deudas()).forEach(x -> ficha.agregarDeuda(new Deuda(x.institucion().trim(), x.monto(), x.estado())));
        porDefecto(dto.beneficios()).forEach(x -> ficha.agregarBeneficio(new Beneficio(x.nombre().trim(), x.monto(), x.estado())));
        porDefecto(dto.documentos()).forEach(x -> ficha.agregarDocumento(new Documento(x.nombre().trim(), x.estado())));
    }

    private static <T> List<T> porDefecto(List<T> lista) {
        return lista == null ? List.of() : lista;
    }

    // minusculas y sin tildes, para buscar "concepcion" y encontrar "Concepción"
    static String normalizar(String texto) {
        if (texto == null) {
            return "";
        }
        return Normalizer.normalize(texto.trim().toLowerCase(), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
    }
}
