package upeu.bibliotech_v2.controller;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** GET /api/sesion: el frontend comprueba usuario y clave y obtiene los roles del usuario. */
@RestController
@RequestMapping("/api/sesion")
public class SesionController {

    public record Sesion(String usuario, List<String> roles) {
    }

    @GetMapping
    public Sesion actual(Authentication autenticacion) {
        List<String> roles = autenticacion.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(autoridad -> autoridad.startsWith("ROLE_")) // Spring Security 7 agrega también FACTOR_PASSWORD
                .map(rol -> rol.substring("ROLE_".length()))
                .sorted()
                .toList();
        return new Sesion(autenticacion.getName(), roles);
    }
}
