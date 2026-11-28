package upeu.bibliotech_v2.exception;

/** Datos de entrada que no cumplen la regla (HTTP 400). */
public class DatosInvalidosException extends RuntimeException {
    public DatosInvalidosException(String mensaje) {
        super(mensaje);
    }
}
