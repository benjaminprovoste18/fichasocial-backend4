package cl.duoc.fichasocial.service;

import cl.duoc.fichasocial.dto.CambioEstadoDTO;
import cl.duoc.fichasocial.dto.SolicitudCrearDTO;
import cl.duoc.fichasocial.exception.ConflictoException;
import cl.duoc.fichasocial.exception.ReglaNegocioException;
import cl.duoc.fichasocial.model.*;
import cl.duoc.fichasocial.repository.SolicitudRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

// Pruebas unitarias de las reglas de negocio de las solicitudes (con Mockito, sin base de datos)
@ExtendWith(MockitoExtension.class)
class SolicitudServiceTest {

    @Mock
    private SolicitudRepository solicitudRepository;

    @Mock
    private FichaService fichaService;

    @InjectMocks
    private SolicitudService solicitudService;

    private Usuario ciudadano;
    private Usuario otroCiudadano;
    private Ficha ficha;

    @BeforeEach
    void preparar() {
        ciudadano = new Usuario("Carmen", "carmen@test.cl", "x", Rol.CIUDADANO);
        ciudadano.setId(1L);
        otroCiudadano = new Usuario("Pedro", "pedro@test.cl", "x", Rol.CIUDADANO);
        otroCiudadano.setId(2L);

        ficha = new Ficha();
        ficha.setRut("11111111-1");
        ficha.setNombre("Rosa Elena Fuentes Araya");
        ficha.setFechaNacimiento(LocalDate.of(1941, 3, 12));
        ficha.setFechaDefuncion(LocalDate.of(2024, 7, 2));
        ficha.setRegion(new Region("Valparaíso"));
        ficha.agregarBeneficio(new Beneficio("Cuota mortuoria", 650000, "pendiente"));
    }

    @Test
    void creaLaSolicitudEnEstadoPendiente() {
        when(fichaService.obtener("11111111-1")).thenReturn(ficha);
        when(solicitudRepository.existsByUsuarioAndFichaAndTipoAndEstadoIn(any(), any(), any(), anyCollection()))
                .thenReturn(false);
        when(solicitudRepository.save(any(Solicitud.class))).thenAnswer(i -> i.getArgument(0));

        var dto = solicitudService.crear(new SolicitudCrearDTO("11111111-1", TipoSolicitud.COBRO_BENEFICIO,
                "Quiero cobrar la cuota mortuoria"), ciudadano);

        assertEquals(EstadoSolicitud.PENDIENTE, dto.estado());
        assertEquals("11111111-1", dto.fichaRut());
        verify(solicitudRepository).save(any(Solicitud.class));
    }

    @Test
    void noDejaRepetirUnTramiteQueSigueAbierto() {
        when(fichaService.obtener("11111111-1")).thenReturn(ficha);
        when(solicitudRepository.existsByUsuarioAndFichaAndTipoAndEstadoIn(any(), any(), any(), anyCollection()))
                .thenReturn(true);

        assertThrows(ConflictoException.class, () -> solicitudService.crear(
                new SolicitudCrearDTO("11111111-1", TipoSolicitud.COBRO_BENEFICIO, "Otra vez la misma solicitud"), ciudadano));
        verify(solicitudRepository, never()).save(any());
    }

    @Test
    void noDejaPedirOrientacionDeDeudasSiNoHayDeudas() {
        when(fichaService.obtener("11111111-1")).thenReturn(ficha);

        assertThrows(ReglaNegocioException.class, () -> solicitudService.crear(
                new SolicitudCrearDTO("11111111-1", TipoSolicitud.ORIENTACION_DEUDAS, "Tengo dudas con las deudas"), ciudadano));
    }

    @Test
    void rechazarSinMotivoNoSePuede() {
        Solicitud solicitud = new Solicitud(ciudadano, ficha, TipoSolicitud.CERTIFICADO, "Necesito el certificado");
        when(solicitudRepository.findWithDetalleById(5L)).thenReturn(Optional.of(solicitud));

        assertThrows(ReglaNegocioException.class,
                () -> solicitudService.cambiarEstado(5L, new CambioEstadoDTO(EstadoSolicitud.RECHAZADA, " ")));
    }

    @Test
    void unaSolicitudAprobadaYaNoCambia() {
        Solicitud solicitud = new Solicitud(ciudadano, ficha, TipoSolicitud.CERTIFICADO, "Necesito el certificado");
        solicitud.setEstado(EstadoSolicitud.APROBADA);
        when(solicitudRepository.findWithDetalleById(5L)).thenReturn(Optional.of(solicitud));

        assertThrows(ReglaNegocioException.class,
                () -> solicitudService.cambiarEstado(5L, new CambioEstadoDTO(EstadoSolicitud.EN_REVISION, null)));
    }

    @Test
    void pasaDePendienteAEnRevision() {
        Solicitud solicitud = new Solicitud(ciudadano, ficha, TipoSolicitud.CERTIFICADO, "Necesito el certificado");
        when(solicitudRepository.findWithDetalleById(5L)).thenReturn(Optional.of(solicitud));

        var dto = solicitudService.cambiarEstado(5L, new CambioEstadoDTO(EstadoSolicitud.EN_REVISION, "La estamos revisando"));

        assertEquals(EstadoSolicitud.EN_REVISION, dto.estado());
        assertEquals("La estamos revisando", dto.respuesta());
        assertNotNull(dto.fechaActualizacion());
    }

    @Test
    void unCiudadanoNoVeSolicitudesAjenas() {
        Solicitud solicitud = new Solicitud(ciudadano, ficha, TipoSolicitud.CERTIFICADO, "Necesito el certificado");
        when(solicitudRepository.findWithDetalleById(5L)).thenReturn(Optional.of(solicitud));

        assertThrows(AccessDeniedException.class, () -> solicitudService.buscar(5L, otroCiudadano));
    }

    @Test
    void elCiudadanoSoloCancelaSiSiguePendiente() {
        Solicitud solicitud = new Solicitud(ciudadano, ficha, TipoSolicitud.CERTIFICADO, "Necesito el certificado");
        solicitud.setEstado(EstadoSolicitud.EN_REVISION);
        when(solicitudRepository.findWithDetalleById(5L)).thenReturn(Optional.of(solicitud));

        assertThrows(ReglaNegocioException.class, () -> solicitudService.eliminar(5L, ciudadano));
        verify(solicitudRepository, never()).delete(any());
    }
}
