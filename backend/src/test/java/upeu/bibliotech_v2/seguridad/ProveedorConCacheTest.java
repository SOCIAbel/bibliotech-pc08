package upeu.bibliotech_v2.seguridad;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Caché de credenciales verificadas: BCrypt se calcula una vez por usuario y clave cada 5 minutos. */
@DisplayName("A01 · Proveedor con caché de credenciales verificadas")
class ProveedorConCacheTest {

    private final AuthenticationProvider bcrypt = mock(AuthenticationProvider.class);
    private final Authentication autenticado = UsernamePasswordAuthenticationToken.authenticated("bibliotecario", null, null);
    private Instant ahora;
    private ProveedorConCache proveedor;

    @BeforeEach
    void preparar() {
        ahora = Instant.parse("2026-11-30T12:00:00Z");
        Clock reloj = mock(Clock.class);
        when(reloj.instant()).thenAnswer(i -> ahora);
        when(reloj.getZone()).thenReturn(ZoneOffset.UTC);
        proveedor = new ProveedorConCache(bcrypt, Duration.ofMinutes(5), reloj);
    }

    private static Authentication solicitud(String usuario, String clave) {
        return UsernamePasswordAuthenticationToken.unauthenticated(usuario, clave);
    }

    @Test
    @DisplayName("Credenciales correctas repetidas: BCrypt se ejecuta una sola vez")
    void recuerdaCredencialesCorrectas() {
        when(bcrypt.authenticate(any())).thenReturn(autenticado);
        proveedor.authenticate(solicitud("bibliotecario", "clave-correcta-123"));
        Authentication segunda = proveedor.authenticate(solicitud("bibliotecario", "clave-correcta-123"));
        assertSame(autenticado, segunda);
        verify(bcrypt, times(1)).authenticate(any());
    }

    @Test
    @DisplayName("Clave incorrecta: no se recuerda y cada intento vuelve a BCrypt")
    void noRecuerdaClavesIncorrectas() {
        when(bcrypt.authenticate(any())).thenThrow(new BadCredentialsException("mala"));
        assertThrows(BadCredentialsException.class, () -> proveedor.authenticate(solicitud("bibliotecario", "mala")));
        assertThrows(BadCredentialsException.class, () -> proveedor.authenticate(solicitud("bibliotecario", "mala")));
        verify(bcrypt, times(2)).authenticate(any());
    }

    @Test
    @DisplayName("Otra clave para el mismo usuario no aprovecha la caché")
    void otraClaveNoAprovechaLaCache() {
        when(bcrypt.authenticate(any())).thenReturn(autenticado).thenThrow(new BadCredentialsException("mala"));
        proveedor.authenticate(solicitud("bibliotecario", "clave-correcta-123"));
        assertThrows(BadCredentialsException.class, () -> proveedor.authenticate(solicitud("bibliotecario", "clave-adivinada")));
    }

    @Test
    @DisplayName("Pasados 5 minutos la credencial se vuelve a verificar")
    void caducaALosCincoMinutos() {
        when(bcrypt.authenticate(any())).thenReturn(autenticado);
        proveedor.authenticate(solicitud("bibliotecario", "clave-correcta-123"));
        ahora = ahora.plus(Duration.ofMinutes(5)).plusSeconds(1);
        proveedor.authenticate(solicitud("bibliotecario", "clave-correcta-123"));
        verify(bcrypt, times(2)).authenticate(any());
    }

    @Test
    @DisplayName("La caché tiene un tamaño máximo y la huella no contiene la clave")
    void limiteYHuella() {
        when(bcrypt.authenticate(any())).thenReturn(autenticado);
        for (int i = 0; i <= ProveedorConCache.MAXIMO_ENTRADAS; i++) {
            proveedor.authenticate(solicitud("usuario" + i, "clave-correcta-123"));
        }
        proveedor.authenticate(solicitud("usuario0", "clave-correcta-123"));
        verify(bcrypt, times(ProveedorConCache.MAXIMO_ENTRADAS + 2)).authenticate(any());
        String huella = ProveedorConCache.huella("bibliotecario", "clave-correcta-123");
        assertEquals(64, huella.length());
        assertFalse(huella.contains("clave"));
        assertTrue(proveedor.supports(UsernamePasswordAuthenticationToken.class));
    }
}
