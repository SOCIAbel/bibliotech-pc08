package upeu.bibliotech_v2.seguridad;

import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * HTTP Basic envía usuario y clave en cada petición, y BCrypt es lento a propósito: JMeter midió
 * p95 ≈ 1 s con 50 usuarios. Este proveedor recuerda por unos minutos las credenciales que ya
 * pasaron BCrypt; solo guarda su huella SHA-256, nunca la clave. Las credenciales incorrectas
 * no se recuerdan: cada intento fallido vuelve a pasar por BCrypt.
 */
public class ProveedorConCache implements AuthenticationProvider {

    static final int MAXIMO_ENTRADAS = 100;

    private final AuthenticationProvider delegado;
    private final Duration vigencia;
    private final Clock reloj;
    private final Map<String, Verificada> verificadas = new ConcurrentHashMap<>();

    private record Verificada(Authentication autenticacion, Instant vence) {
    }

    public ProveedorConCache(AuthenticationProvider delegado, Duration vigencia, Clock reloj) {
        this.delegado = delegado;
        this.vigencia = vigencia;
        this.reloj = reloj;
    }

    @Override
    public Authentication authenticate(Authentication solicitud) {
        String huella = huella(solicitud.getName(), String.valueOf(solicitud.getCredentials()));
        Verificada previa = verificadas.get(huella);
        if (previa != null && previa.vence().isAfter(reloj.instant())) {
            return previa.autenticacion();
        }
        Authentication resultado = delegado.authenticate(solicitud);   // BCrypt; lanza excepción si falla
        if (verificadas.size() >= MAXIMO_ENTRADAS) {
            verificadas.clear();
        }
        verificadas.put(huella, new Verificada(resultado, reloj.instant().plus(vigencia)));
        return resultado;
    }

    @Override
    public boolean supports(Class<?> tipo) {
        return UsernamePasswordAuthenticationToken.class.isAssignableFrom(tipo);
    }

    static String huella(String usuario, String clave) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256")
                    .digest((usuario + '\u0000' + clave).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 no disponible", e);
        }
    }
}
