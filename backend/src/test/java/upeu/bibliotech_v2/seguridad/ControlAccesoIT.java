package upeu.bibliotech_v2.seguridad;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import upeu.bibliotech_v2.model.Estudiante;
import upeu.bibliotech_v2.model.Libro;
import upeu.bibliotech_v2.repository.EstudianteRepository;
import upeu.bibliotech_v2.repository.LibroRepository;
import upeu.bibliotech_v2.repository.PrestamoRepository;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * A01 – Control de acceso roto. Cada prueba usa las cuentas reales del perfil "test"
 * (HTTP Basic contra BCrypt), sin simular la autenticación.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DisplayName("A01 · Control de acceso por roles")
class ControlAccesoIT {

    private static final String BIBLIOTECARIO = "bibliotecario";
    private static final String CLAVE_BIBLIOTECARIO = "clave-prueba-bibliotecario";
    private static final String ASISTENTE = "asistente";
    private static final String CLAVE_ASISTENTE = "clave-prueba-asistente";

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private LibroRepository libroRepository;
    @Autowired
    private EstudianteRepository estudianteRepository;
    @Autowired
    private PrestamoRepository prestamoRepository;

    private Libro libro;
    private Estudiante estudiante;

    @BeforeEach
    void prepararDatos() {
        prestamoRepository.deleteAll();
        libroRepository.deleteAll();
        estudianteRepository.deleteAll();
        libro = libroRepository.save(new Libro("978-500", "Seguridad en Java", "OWASP", 3));
        estudiante = estudianteRepository.save(new Estudiante("70000501", "Ana Torres", Estudiante.ACTIVO));
    }

    private String cuerpoPrestamo() {
        return "{\"estudianteId\":" + estudiante.getId() + ",\"libroId\":" + libro.getId() + "}";
    }

    @Test
    @DisplayName("Sin credenciales: el catálogo es público (GET /api/libros -> 200)")
    void anonimoConsultaElCatalogo() throws Exception {
        mockMvc.perform(get("/api/libros"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].isbn").value("978-500"));
    }

    @Test
    @DisplayName("Sin credenciales: POST /api/prestamos -> 401 y el stock no cambia")
    void anonimoNoRegistraPrestamos() throws Exception {
        mockMvc.perform(post("/api/prestamos").contentType(MediaType.APPLICATION_JSON).content(cuerpoPrestamo()))
                .andExpect(status().isUnauthorized())
                .andExpect(header().doesNotExist("WWW-Authenticate"))
                .andExpect(jsonPath("$.mensaje").value("Debe iniciar sesión para realizar esta operación"));
        assertEquals(0, prestamoRepository.count(), "No se registró ningún préstamo");
        assertEquals(3, libroRepository.findById(libro.getId()).orElseThrow().getEjemplaresDisponibles());
    }

    @Test
    @DisplayName("Sin credenciales: los datos personales (DNI) no se exponen (GET /api/estudiantes -> 401)")
    void anonimoNoVeEstudiantes() throws Exception {
        mockMvc.perform(get("/api/estudiantes"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Clave incorrecta -> 401")
    void claveIncorrecta() throws Exception {
        mockMvc.perform(get("/api/prestamos").with(httpBasic(BIBLIOTECARIO, "clave-equivocada-123")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("ASISTENTE no puede registrar libros (POST /api/libros -> 403)")
    void asistenteNoRegistraLibros() throws Exception {
        mockMvc.perform(post("/api/libros").with(httpBasic(ASISTENTE, CLAVE_ASISTENTE))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"isbn\":\"978-501\",\"titulo\":\"T\",\"autor\":\"A\",\"ejemplaresDisponibles\":1}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.mensaje").value("No tiene permiso para realizar esta operación"));
        assertEquals(1, libroRepository.count(), "No se registró el libro");
    }

    @Test
    @DisplayName("ASISTENTE sí registra préstamos (POST /api/prestamos -> 201)")
    void asistenteRegistraPrestamos() throws Exception {
        mockMvc.perform(post("/api/prestamos").with(httpBasic(ASISTENTE, CLAVE_ASISTENTE))
                        .contentType(MediaType.APPLICATION_JSON).content(cuerpoPrestamo()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.libro.ejemplaresDisponibles").value(2));
    }

    @Test
    @DisplayName("BIBLIOTECARIO registra libros (POST /api/libros -> 201)")
    void bibliotecarioRegistraLibros() throws Exception {
        mockMvc.perform(post("/api/libros").with(httpBasic(BIBLIOTECARIO, CLAVE_BIBLIOTECARIO))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"isbn\":\"978-502\",\"titulo\":\"OWASP Top 10\",\"autor\":\"OWASP\",\"ejemplaresDisponibles\":1}"))
                .andExpect(status().isCreated());
    }

    @Test
    @DisplayName("GET /api/sesion devuelve el usuario y su rol")
    void sesionDevuelveRoles() throws Exception {
        mockMvc.perform(get("/api/sesion").with(httpBasic(ASISTENTE, CLAVE_ASISTENTE)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.usuario").value(ASISTENTE))
                .andExpect(jsonPath("$.roles.length()").value(1))
                .andExpect(jsonPath("$.roles[0]").value(SeguridadConfig.ASISTENTE));
    }

    @Test
    @DisplayName("Denegar por defecto: una ruta no declarada -> 403 incluso para BIBLIOTECARIO")
    void rutaNoDeclaradaSeDeniega() throws Exception {
        mockMvc.perform(delete("/api/libros/" + libro.getId()).with(httpBasic(BIBLIOTECARIO, CLAVE_BIBLIOTECARIO)))
                .andExpect(status().isForbidden());
        assertEquals(1, libroRepository.count());
    }

    @Test
    @DisplayName("A02: la API envía cabeceras de seguridad (nosniff, DENY, no-store)")
    void cabecerasDeSeguridad() throws Exception {
        mockMvc.perform(get("/api/libros"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("X-Frame-Options", "DENY"))
                .andExpect(header().string("Cache-Control", containsString("no-store")));
    }
}
