package cl.duoc.fichasocial.exception;

// Datos que pasan las validaciones basicas pero rompen una regla del negocio -> 400
public class ReglaNegocioException extends RuntimeException {
    public ReglaNegocioException(String mensaje) {
        super(mensaje);
    }
}
