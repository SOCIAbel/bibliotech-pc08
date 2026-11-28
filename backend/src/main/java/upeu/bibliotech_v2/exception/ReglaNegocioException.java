package upeu.bibliotech_v2.exception;

/** La operación viola una regla de negocio o de unicidad (HTTP 409). */
public class ReglaNegocioException extends RuntimeException {
    public ReglaNegocioException(String mensaje) {
        super(mensaje);
    }
}
