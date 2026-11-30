package cl.duoc.fichasocial.model;

public enum EstadoSolicitud {
    PENDIENTE,
    EN_REVISION,
    APROBADA,
    RECHAZADA;

    // Una solicitud abierta todavia se puede revisar o cancelar.
    public boolean estaAbierta() {
        return this == PENDIENTE || this == EN_REVISION;
    }
}
