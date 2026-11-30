package upeu.bibliotech_v2.seguridad;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import upeu.bibliotech_v2.model.Libro;
import upeu.bibliotech_v2.repository.EstudianteRepository;
import upeu.bibliotech_v2.repository.LibroRepository;
import upeu.bibliotech_v2.repository.PrestamoRepository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * A05 – Inyección. Cargas típicas de inyección SQL y de script contra los endpoints reales (H2):
 * o se rechazan por tipo/lista blanca, o se guardan como texto sin ejecutarse.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@WithMockUser(roles = SeguridadConfig.BIBLIOTECARIO)
@DisplayName("A05 · Inyección")
class InyeccionIT {

    private static final String SQL = "' OR '1'='1";

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private LibroRepository libroRepository;
    @Autowired
    private EstudianteRepository estudianteRepository;
    @Autowired
    private PrestamoRepository prestamoRepository;

    private Libro libro;

    @BeforeEach
    void prepararDatos() {
        prestamoRepository.deleteAll();
        libroRepository.deleteAll();
        estudianteRepository.deleteAll();
        libro = libroRepository.save(new Libro("978-600", "Inyección", "OWASP", 2));
    }

    @Test
    @DisplayName("\"estudianteId\": \"1 OR 1=1\" -> 400 (el id debe ser numérico) y no se registra nada")
    void idConSqlEnElJson() throws Exception {
        mockMvc.perform(post("/api/prestamos").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"estudianteId\":\"1 OR 1=1\",\"libroId\":" + libro.getId() + "}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("El cuerpo de la solicitud no es un JSON válido o tiene datos de tipo incorrecto"));
        assertEquals(0, prestamoRepository.count());
    }

    @Test
    @DisplayName("GET /api/libros/1 OR 1=1 -> 400 (no devuelve todos los libros)")
    void idConSqlEnLaRuta() throws Exception {
        mockMvc.perform(get("/api/libros/{id}", "1 OR 1=1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("Un parámetro de la solicitud tiene un formato inválido"));
    }

    @Test
    @DisplayName("DNI con SQL -> 400 por la lista blanca de 8 dígitos")
    void dniConSqlSeRechaza() throws Exception {
        mockMvc.perform(post("/api/estudiantes").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"dni\":\"" + SQL + "\",\"nombre\":\"Intruso\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("El DNI debe tener exactamente 8 dígitos"));
        assertEquals(0, estudianteRepository.count());
    }

    @Test
    @DisplayName("ISBN con comillas -> 400 por la lista blanca del ISBN")
    void isbnConSqlSeRechaza() throws Exception {
        mockMvc.perform(post("/api/libros").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"isbn\":\"978" + SQL + "\",\"titulo\":\"T\",\"autor\":\"A\",\"ejemplaresDisponibles\":1}"))
                .andExpect(status().isBadRequest());
        assertEquals(1, libroRepository.count());
    }

    @Test
    @DisplayName("SQL y <script> en texto libre se guardan como datos: la tabla sigue existiendo")
    void textoConSqlSeGuardaComoDato() throws Exception {
        String titulo = "x'); DROP TABLE libros;--";
        String autor = "<script>alert(1)</script>";
        mockMvc.perform(post("/api/libros").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"isbn\":\"978-601\",\"titulo\":\"" + titulo + "\",\"autor\":\"" + autor + "\",\"ejemplaresDisponibles\":1}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.titulo").value(titulo));
        mockMvc.perform(get("/api/libros"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[1].autor").value(autor));
    }
}
