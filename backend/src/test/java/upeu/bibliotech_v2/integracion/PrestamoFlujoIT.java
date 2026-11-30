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
import upeu.bibliotech_v2.service.PrestamoService;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * @SpringBootTest del flujo completo con base de datos de prueba H2 (perfil "test").
 * Cada prueba parte de datos controlados que se crean en @BeforeEach.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@WithMockUser(roles = SeguridadConfig.BIBLIOTECARIO)
@DisplayName("Integración: flujo de préstamo y devolución")
class PrestamoFlujoIT {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private LibroRepository libroRepository;
    @Autowired
    private EstudianteRepository estudianteRepository;
    @Autowired
    private PrestamoRepository prestamoRepository;
    @Autowired
    private PrestamoService prestamoService;

    private Libro libroConEjemplares;
    private Libro libroSinEjemplares;
    private Estudiante estudiante;

    @BeforeEach
    void datosControlados() {
        prestamoRepository.deleteAll();
        libroRepository.deleteAll();
        estudianteRepository.deleteAll();
        libroConEjemplares = libroRepository.save(new Libro("978-100", "Effective Java", "Bloch", 2));
        libroSinEjemplares = libroRepository.save(new Libro("978-200", "Design Patterns", "Gamma", 0));
        estudiante = estudianteRepository.save(new Estudiante("70000001", "Juan Perez", Estudiante.ACTIVO));
    }

    private String cuerpo(Long estudianteId, Long libroId) {
        return "{\"estudianteId\":" + estudianteId + ",\"libroId\":" + libroId + "}";
    }

    @Test
    @DisplayName("Registrar préstamo baja un ejemplar en la base de datos")
    void prestamoBajaEjemplar() throws Exception {
        // Act
        mockMvc.perform(post("/api/prestamos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo(estudiante.getId(), libroConEjemplares.getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("ACTIVO"))
                .andExpect(jsonPath("$.libro.ejemplaresDisponibles").value(1));
        // Assert
        assertEquals(1, libroRepository.findById(libroConEjemplares.getId()).orElseThrow()
                .getEjemplaresDisponibles());
        assertEquals(1, prestamoRepository.count());
    }

    @Test
    @DisplayName("Sin ejemplares el préstamo se rechaza (409) y no se guarda")
    void sinEjemplaresSeRechaza() throws Exception {
        // Act
        mockMvc.perform(post("/api/prestamos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo(estudiante.getId(), libroSinEjemplares.getId())))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("El libro no tiene ejemplares disponibles"));
        // Assert
        assertEquals(0, prestamoRepository.count());
    }

    @Test
    @DisplayName("Un cuarto préstamo activo se rechaza (máximo 3)")
    void maximoTresPrestamos() throws Exception {
        // Arrange
        for (int i = 0; i < 3; i++) {
            prestamoRepository.save(new Prestamo(estudiante, libroConEjemplares, LocalDate.now(), Prestamo.ACTIVO));
        }
        // Act + Assert
        mockMvc.perform(post("/api/prestamos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo(estudiante.getId(), libroConEjemplares.getId())))
                .andExpect(status().isConflict());
        assertEquals(2, libroRepository.findById(libroConEjemplares.getId()).orElseThrow()
                .getEjemplaresDisponibles());
    }

    @Test
    @DisplayName("Libro inexistente -> 404")
    void libroInexistente() throws Exception {
        mockMvc.perform(post("/api/prestamos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo(estudiante.getId(), 999_999L)))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Devolver restituye el ejemplar y el préstamo pasa a DEVUELTO")
    void devolverRestituye() throws Exception {
        // Arrange
        Libro libro = libroRepository.findById(libroConEjemplares.getId()).orElseThrow();
        libro.setEjemplaresDisponibles(1);
        libroRepository.save(libro);
        Prestamo prestamo = prestamoRepository.save(
                new Prestamo(estudiante, libro, LocalDate.now(), Prestamo.ACTIVO));
        // Act
        mockMvc.perform(put("/api/prestamos/{id}/devolucion", prestamo.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("DEVUELTO"));
        // Assert
        assertEquals(2, libroRepository.findById(libro.getId()).orElseThrow().getEjemplaresDisponibles());
        // Una segunda devolución se rechaza
        mockMvc.perform(put("/api/prestamos/{id}/devolucion", prestamo.getId()))
                .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("Devolver un préstamo inexistente -> 404")
    void devolverInexistente() throws Exception {
        mockMvc.perform(put("/api/prestamos/{id}/devolucion", 999_999L))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Registrar estudiante vía API -> 201 ACTIVO; DNI repetido -> 409; listado 200")
    void registrarEstudiante() throws Exception {
        mockMvc.perform(post("/api/estudiantes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"dni\":\"70000099\",\"nombre\":\"Ana Torres\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("ACTIVO"));
        mockMvc.perform(post("/api/estudiantes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"dni\":\"70000099\",\"nombre\":\"Repetido\"}"))
                .andExpect(status().isConflict());
        mockMvc.perform(get("/api/estudiantes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    @DisplayName("Registrar y consultar libros con la base de datos real de prueba")
    void registrarYConsultarLibro() throws Exception {
        mockMvc.perform(post("/api/libros")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"isbn\":\"978-300\",\"titulo\":\"Refactoring\",\"autor\":\"Fowler\",\"ejemplaresDisponibles\":-1}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/libros")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"isbn\":\"978-100\",\"titulo\":\"Repetido\",\"autor\":\"X\",\"ejemplaresDisponibles\":1}"))
                .andExpect(status().isConflict());
        mockMvc.perform(get("/api/libros/{id}", libroSinEjemplares.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("NO DISPONIBLE"));
        mockMvc.perform(get("/api/libros"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
        mockMvc.perform(get("/api/prestamos"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Concurrencia: préstamos y devoluciones simultáneos no pierden ejemplares (hallazgo JMeter)")
    void concurrenciaNoPierdeEjemplares() throws Exception {
        // Arrange: un libro con 1000 ejemplares y 10 estudiantes que prestan y devuelven a la vez
        Libro libro = libroRepository.save(new Libro("978-900", "Concurrencia", "JMeter", 1000));
        List<Estudiante> estudiantes = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            estudiantes.add(estudianteRepository.save(new Estudiante("8000000" + i, "Hilo " + i, Estudiante.ACTIVO)));
        }
        ExecutorService hilos = Executors.newFixedThreadPool(10);
        List<Future<?>> tareas = new ArrayList<>();
        // Act
        for (Estudiante e : estudiantes) {
            tareas.add(hilos.submit(() -> {
                for (int k = 0; k < 20; k++) {
                    Prestamo p = prestamoService.registrarPrestamo(e.getId(), libro.getId());
                    prestamoService.devolverLibro(p.getId());
                }
                return null;
            }));
        }
        for (Future<?> t : tareas) {
            t.get();
        }
        hilos.shutdown();
        // Assert: 200 préstamos y 200 devoluciones, el stock vuelve exactamente a 1000
        assertEquals(1000, libroRepository.findById(libro.getId()).orElseThrow().getEjemplaresDisponibles());
        assertEquals(200, prestamoRepository.countByEstudianteIdAndEstado(estudiantes.get(0).getId(), Prestamo.DEVUELTO) * 10);
    }
}
