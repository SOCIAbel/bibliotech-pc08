package upeu.bibliotech_v2.seguridad;

import jakarta.servlet.DispatcherType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * A01 – Control de acceso. Reglas (denegar por defecto):
 * <ul>
 *   <li>Catálogo público: GET /api/libros y GET /api/libros/{id}.</li>
 *   <li>ASISTENTE y BIBLIOTECARIO: consultar estudiantes y préstamos, registrar préstamos y devoluciones.</li>
 *   <li>Solo BIBLIOTECARIO: registrar libros y estudiantes.</li>
 *   <li>Cualquier otra ruta o método: denegado.</li>
 * </ul>
 * La API no guarda sesión ni usa cookies (STATELESS): cada petición trae su cabecera Authorization,
 * por eso no aplica CSRF (el navegador no adjunta esas credenciales por sí solo).
 */
@Configuration
@EnableConfigurationProperties(PropiedadesSeguridad.class)
public class SeguridadConfig {

    public static final String BIBLIOTECARIO = "BIBLIOTECARIO";
    public static final String ASISTENTE = "ASISTENTE";

    private static final Logger log = LoggerFactory.getLogger(SeguridadConfig.class);

    /** Tiempo que se recuerdan las credenciales ya verificadas con BCrypt (ver {@link ProveedorConCache}). */
    static final Duration VIGENCIA_CREDENCIALES = Duration.ofMinutes(5);

    @Bean
    SecurityFilterChain cadenaDeSeguridad(HttpSecurity http, RespuestaSeguridad respuesta,
                                          UserDetailsService cuentas, PasswordEncoder codificador) throws Exception {
        DaoAuthenticationProvider bcrypt = new DaoAuthenticationProvider(cuentas);
        bcrypt.setPasswordEncoder(codificador);
        http
                .authenticationManager(new ProviderManager(
                        new ProveedorConCache(bcrypt, VIGENCIA_CREDENCIALES, Clock.systemUTC())))
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .httpBasic(basic -> basic.authenticationEntryPoint(respuesta))
                .exceptionHandling(e -> e.authenticationEntryPoint(respuesta).accessDeniedHandler(respuesta))
                .authorizeHttpRequests(reglas -> reglas
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/libros", "/api/libros/*").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/libros", "/api/estudiantes").hasRole(BIBLIOTECARIO)
                        .requestMatchers(HttpMethod.GET, "/api/estudiantes", "/api/prestamos", "/api/sesion")
                            .hasAnyRole(BIBLIOTECARIO, ASISTENTE)
                        .requestMatchers(HttpMethod.POST, "/api/prestamos").hasAnyRole(BIBLIOTECARIO, ASISTENTE)
                        .requestMatchers(HttpMethod.PUT, "/api/prestamos/*/devolucion").hasAnyRole(BIBLIOTECARIO, ASISTENTE)
                        .anyRequest().denyAll());
        return http.build();
    }

    /** BCrypt (con prefijo {bcrypt}): la clave en memoria nunca queda en texto plano. */
    @Bean
    PasswordEncoder codificadorDeClaves() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    @Bean
    UserDetailsService cuentasDelPersonal(PropiedadesSeguridad propiedades, PasswordEncoder codificador) {
        List<UserDetails> cuentas = new ArrayList<>();
        agregar(cuentas, propiedades.bibliotecario(), BIBLIOTECARIO, codificador);
        agregar(cuentas, propiedades.asistente(), ASISTENTE, codificador);
        if (cuentas.isEmpty()) {
            log.warn("No hay cuentas configuradas (BIBLIOTECARIO_CLAVE / ASISTENTE_CLAVE, mínimo {} caracteres): "
                    + "la API solo permite consultar el catálogo.", PropiedadesSeguridad.LONGITUD_MINIMA_CLAVE);
        }
        return new InMemoryUserDetailsManager(cuentas);
    }

    private static void agregar(List<UserDetails> cuentas, PropiedadesSeguridad.Cuenta cuenta, String rol,
                                PasswordEncoder codificador) {
        if (cuenta == null || !cuenta.habilitada()) {
            log.warn("La cuenta con rol {} está deshabilitada: falta su clave o tiene menos de {} caracteres.",
                    rol, PropiedadesSeguridad.LONGITUD_MINIMA_CLAVE);
            return;
        }
        cuentas.add(User.withUsername(cuenta.usuario())
                .password(codificador.encode(cuenta.clave()))
                .roles(rol)
                .build());
    }
}
