package cl.duoc.fichasocial.exception;

// El registro ya existe o choca con otro -> 409
public class ConflictoException extends RuntimeException {
    public ConflictoException(String mensaje) {
        super(mensaje);
    }
}
