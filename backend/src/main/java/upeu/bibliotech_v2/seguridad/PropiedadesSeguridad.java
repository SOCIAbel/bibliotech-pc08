package upeu.bibliotech_v2.seguridad;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * A01/A02: cuentas del personal de la biblioteca. Las claves llegan por variables de entorno
 * (BIBLIOTECARIO_CLAVE, ASISTENTE_CLAVE) y nunca se guardan en el repositorio.
 */
@ConfigurationProperties("bibliotech.seguridad")
public record PropiedadesSeguridad(Cuenta bibliotecario, Cuenta asistente) {

    /** Longitud mínima de una clave; una clave más corta deja la cuenta deshabilitada. */
    public static final int LONGITUD_MINIMA_CLAVE = 12;

    public record Cuenta(String usuario, String clave) {

        /** Una cuenta sin usuario o sin una clave suficientemente larga no se crea (falla cerrada). */
        public boolean habilitada() {
            return usuario != null && !usuario.isBlank()
                    && clave != null && clave.length() >= LONGITUD_MINIMA_CLAVE;
        }
    }
}
