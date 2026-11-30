package cl.duoc.fichasocial.exception;

// Credenciales malas o token de renovacion invalido -> 401
public class NoAutorizadoException extends RuntimeException {
    public NoAutorizadoException(String mensaje) {
        super(mensaje);
    }
}
