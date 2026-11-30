package cl.duoc.fichasocial.config;

import cl.duoc.fichasocial.dto.FichaDTO;
import cl.duoc.fichasocial.model.*;
import cl.duoc.fichasocial.repository.*;
import cl.duoc.fichasocial.service.FichaService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.InputStream;
import java.time.LocalDateTime;
import java.util.List;

// Carga los datos de prueba la primera vez que se levanta el backend
// (si las tablas ya tienen datos no hace nada). Todo es ficticio.
@Component
public class DataLoader implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataLoader.class);

    private static final List<String> REGIONES = List.of(
            "Arica y Parinacota", "Tarapacá", "Antofagasta", "Atacama", "Coquimbo", "Valparaíso",
            "Metropolitana", "O'Higgins", "Maule", "Ñuble", "Biobío", "La Araucanía", "Los Ríos",
            "Los Lagos", "Aysén", "Magallanes");

    private final RegionRepository regionRepository;
    private final UsuarioRepository usuarioRepository;
    private final FichaRepository fichaRepository;
    private final SolicitudRepository solicitudRepository;
    private final FichaService fichaService;
    private final PasswordEncoder passwordEncoder;
    private final ObjectMapper objectMapper;

    public DataLoader(RegionRepository regionRepository, UsuarioRepository usuarioRepository,
                      FichaRepository fichaRepository, SolicitudRepository solicitudRepository,
                      FichaService fichaService, PasswordEncoder passwordEncoder, ObjectMapper objectMapper) {
        this.regionRepository = regionRepository;
        this.usuarioRepository = usuarioRepository;
        this.fichaRepository = fichaRepository;
        this.solicitudRepository = solicitudRepository;
        this.fichaService = fichaService;
        this.passwordEncoder = passwordEncoder;
        this.objectMapper = objectMapper;
    }

    @Override
    @Transactional
    public void run(String... args) throws Exception {
        if (regionRepository.count() == 0) {
            REGIONES.forEach(nombre -> regionRepository.save(new Region(nombre)));
            log.info("Regiones cargadas: {}", REGIONES.size());
        }

        if (usuarioRepository.count() == 0) {
            usuarioRepository.save(new Usuario("Administrador General", "admin@fichasocial.cl",
                    passwordEncoder.encode("Admin1234"), Rol.ADMIN));
            usuarioRepository.save(new Usuario("Francisca Muñoz (Funcionaria)", "funcionario@fichasocial.cl",
                    passwordEncoder.encode("Funcionario1234"), Rol.FUNCIONARIO));
            usuarioRepository.save(new Usuario("Carmen Gloria Soto", "ciudadano@fichasocial.cl",
                    passwordEncoder.encode("Ciudadano1234"), Rol.CIUDADANO));
            log.info("Usuarios de prueba creados (admin, funcionario y ciudadano)");
        }

        if (fichaRepository.count() == 0) {
            try (InputStream archivo = new ClassPathResource("data/fichas.json").getInputStream()) {
                JsonNode fichas = objectMapper.readTree(archivo).get("fichas");
                for (JsonNode nodo : fichas) {
                    fichaService.crear(objectMapper.treeToValue(nodo, FichaDTO.class));
                }
                log.info("Fichas de prueba cargadas: {}", fichas.size());
            }
        }

        if (solicitudRepository.count() == 0) {
            usuarioRepository.findByEmailIgnoreCase("ciudadano@fichasocial.cl").ifPresent(ciudadano -> {
                Ficha rosa = fichaRepository.findById("11111111-1").orElse(null);
                Ficha hector = fichaRepository.findById("44444444-4").orElse(null);
                if (rosa == null || hector == null) {
                    return;
                }
                Solicitud s1 = new Solicitud(ciudadano, rosa, TipoSolicitud.COBRO_BENEFICIO,
                        "Necesito saber qué documentos llevar para cobrar la cuota mortuoria de mi mamá.");
                s1.setFechaCreacion(LocalDateTime.now().minusDays(3));

                Solicitud s2 = new Solicitud(ciudadano, rosa, TipoSolicitud.CERTIFICADO,
                        "Solicito una copia del certificado de defunción para el trámite de posesión efectiva.");
                s2.setEstado(EstadoSolicitud.APROBADA);
                s2.setRespuesta("Certificado disponible. Puede retirarlo en la oficina o descargarlo en línea.");
                s2.setFechaCreacion(LocalDateTime.now().minusDays(10));
                s2.setFechaActualizacion(LocalDateTime.now().minusDays(8));

                Solicitud s3 = new Solicitud(ciudadano, hector, TipoSolicitud.ORIENTACION_DEUDAS,
                        "Quiero orientación sobre las deudas que quedaron pendientes y quién debe pagarlas.");
                s3.setEstado(EstadoSolicitud.EN_REVISION);
                s3.setFechaCreacion(LocalDateTime.now().minusDays(1));
                s3.setFechaActualizacion(LocalDateTime.now().minusHours(5));

                solicitudRepository.saveAll(List.of(s1, s2, s3));
                log.info("Solicitudes de prueba creadas: 3");
            });
        }
    }
}
