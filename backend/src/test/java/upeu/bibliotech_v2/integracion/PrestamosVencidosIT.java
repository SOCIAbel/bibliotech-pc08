package upeu.bibliotech_v2.integracion;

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
import upeu.bibliotech_v2.model.Estudiante;
import upeu.bibliotech_v2.model.Libro;
import upeu.bibliotech_v2.model.Prestamo;
import upeu.bibliotech_v2.repository.EstudianteRepository;
import upeu.bibliotech_v2.repository.LibroRepository;
import upeu.bibliotech_v2.repository.PrestamoRepository;
import upeu.bibliotech_v2.seguridad.SeguridadConfig;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * RN-05 de punta a punta: POST /api/prestamos con la consulta real sobre H2 (perfil "test").
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@WithMockUser(roles = SeguridadConfig.BIBLIOTECARIO)
@DisplayName("Integración RN-05: préstamos vencidos")
class PrestamosVencidosIT {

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
    void datosControlados() {
        prestamoRepository.deleteAll();
        libroRepository.deleteAll();
        estudianteRepository.deleteAll();
        libro = libroRepository.save(new Libro("978-300", "Clean Code", "Martin", 5));
        estudiante = estudianteRepository.save(new Estudiante("70000009", "Ana Torres", Estudiante.ACTIVO));
    }

    /** Guarda un préstamo con la fecha de vencimiento indicada. */
    private void prestamoQueVence(LocalDate vencimiento, String estado) {
        Prestamo prestamo = new Prestamo(estudiante, libro, vencimiento.minusDays(Prestamo.PLAZO_DIAS), estado);
        prestamoRepository.save(prestamo);
    }

    private String cuerpo() {
        return "{\"estudianteId\":" + estudiante.getId() + ",\"libroId\":" + libro.getId() + "}";
    }

    @Test
    @DisplayName("Préstamo activo vencido ayer -> 409 y no se registra otro")
    void vencidoAyerSeRechaza() throws Exception {
        // Arrange
        prestamoQueVence(LocalDate.now().minusDays(1), Prestamo.ACTIVO);
        // Act + Assert
        mockMvc.perform(post("/api/prestamos").contentType(MediaType.APPLICATION_JSON).content(cuerpo()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje")
                        .value("El estudiante tiene préstamos vencidos: debe devolverlos antes de solicitar otro"));
        assertEquals(1, prestamoRepository.count());
        assertEquals(5, libroRepository.findById(libro.getId()).orElseThrow().getEjemplaresDisponibles());
    }

    @Test
    @DisplayName("Borde: un préstamo que vence hoy todavía no está vencido -> 201")
    void venceHoyNoEstaVencido() throws Exception {
        // Arrange
        prestamoQueVence(LocalDate.now(), Prestamo.ACTIVO);
        // Act + Assert
        mockMvc.perform(post("/api/prestamos").contentType(MediaType.APPLICATION_JSON).content(cuerpo()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.fechaVencimiento")
                        .value(LocalDate.now().plusDays(Prestamo.PLAZO_DIAS).toString()));
        assertEquals(2, prestamoRepository.count());
    }

    @Test
    @DisplayName("Un préstamo vencido que ya fue DEVUELTO no bloquea -> 201")
    void vencidoDevueltoNoBloquea() throws Exception {
        // Arrange
        prestamoQueVence(LocalDate.now().minusDays(10), Prestamo.DEVUELTO);
        // Act + Assert
        mockMvc.perform(post("/api/prestamos").contentType(MediaType.APPLICATION_JSON).content(cuerpo()))
                .andExpect(status().isCreated());
    }
}
