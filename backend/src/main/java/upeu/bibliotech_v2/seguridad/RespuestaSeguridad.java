package upeu.bibliotech_v2.seguridad;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * Respuestas 401/403 con el mismo formato que el resto de la API: {"mensaje": "..."}.
 * No se envía WWW-Authenticate, para que el navegador no muestre su ventana de usuario y clave
 * ni guarde credenciales por su cuenta: el frontend las envía de forma explícita.
 */
@Component
public class RespuestaSeguridad implements AuthenticationEntryPoint, AccessDeniedHandler {

    static final String SIN_SESION = "Debe iniciar sesión para realizar esta operación";
    static final String SIN_PERMISO = "No tiene permiso para realizar esta operación";

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,
                         AuthenticationException e) throws IOException {
        escribir(response, HttpServletResponse.SC_UNAUTHORIZED, SIN_SESION);
    }

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response,
                       AccessDeniedException e) throws IOException {
        escribir(response, HttpServletResponse.SC_FORBIDDEN, SIN_PERMISO);
    }

    private void escribir(HttpServletResponse response, int estado, String mensaje) throws IOException {
        response.setStatus(estado);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write("{\"mensaje\":\"" + mensaje + "\"}");
    }
}
