package upeu.bibliotech_v2.unitarias;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import upeu.bibliotech_v2.exception.RecursoNoEncontradoException;
import upeu.bibliotech_v2.exception.ReglaNegocioException;
import upeu.bibliotech_v2.model.Estudiante;
import upeu.bibliotech_v2.model.Libro;
import upeu.bibliotech_v2.model.Prestamo;
import upeu.bibliotech_v2.repository.EstudianteRepository;
import upeu.bibliotech_v2.repository.LibroRepository;
import upeu.bibliotech_v2.repository.PrestamoRepository;
import upeu.bibliotech_v2.service.PrestamoService;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * Método del camino básico sobre registrarPrestamo() (RN-03).
 * V(G) = 4 decisiones + 1 = 5 caminos independientes; un caso por camino.
 * Ver docs/camino-basico.md para el grafo de flujo.
 */
@DisplayName("Camino básico: registrarPrestamo() RN-03, V(G)=5")
class RegistrarPrestamoCaminoBasicoTest {

    private LibroRepository libroRepository;
    private EstudianteRepository estudianteRepository;
    private PrestamoRepository prestamoRepository;
    private PrestamoService servicio;

    @BeforeEach
    void preparar() {
        libroRepository = Mockito.mock(LibroRepository.class);
        estudianteRepository = Mockito.mock(EstudianteRepository.class);
        prestamoRepository = Mockito.mock(PrestamoRepository.class);
        servicio = new PrestamoService(estudianteRepository, libroRepository, prestamoRepository);
    }

    private void libro(int ejemplares) {
        when(libroRepository.buscarParaActualizar(1L))
                .thenReturn(Optional.of(new Libro("978-1", "Java", "Autor", ejemplares)));
    }

    private void estudiante(String estado) {
        when(estudianteRepository.findById(1L))
                .thenReturn(Optional.of(new Estudiante("70000001", "Juan", estado)));
    }

    @Test
    @DisplayName("C1: 1-D1(V)-2 · el libro no existe")
    void c1_libroNoExiste() {
        // Arrange
        when(libroRepository.buscarParaActualizar(1L)).thenReturn(Optional.empty());
        // Act + Assert
        assertThrows(RecursoNoEncontradoException.class, () -> servicio.registrarPrestamo(1L, 1L));
    }

    @Test
    @DisplayName("C2: 1-D1(F)-D2(V)-3 · sin ejemplares disponibles")
    void c2_sinEjemplares() {
        // Arrange
        libro(0);
        // Act
        ReglaNegocioException e =
                assertThrows(ReglaNegocioException.class, () -> servicio.registrarPrestamo(1L, 1L));
        // Assert
        assertEquals("El libro no tiene ejemplares disponibles", e.getMessage());
    }

    @Test
    @DisplayName("C3: 1-D1(F)-D2(F)-4-D3(V)-5 · estudiante INACTIVO")
    void c3_estudianteInactivo() {
        // Arrange
        libro(2);
        estudiante(Estudiante.INACTIVO);
        // Act
        ReglaNegocioException e =
                assertThrows(ReglaNegocioException.class, () -> servicio.registrarPrestamo(1L, 1L));
        // Assert
        assertEquals("El estudiante no existe o no está ACTIVO", e.getMessage());
    }

    @Test
    @DisplayName("C4: ...D3(F)-6-D4(V)-7 · ya tiene 3 préstamos activos")
    void c4_tresPrestamosActivos() {
        // Arrange
        libro(2);
        estudiante(Estudiante.ACTIVO);
        when(prestamoRepository.countByEstudianteIdAndEstado(1L, Prestamo.ACTIVO)).thenReturn(3L);
        // Act
        ReglaNegocioException e =
                assertThrows(ReglaNegocioException.class, () -> servicio.registrarPrestamo(1L, 1L));
        // Assert
        assertEquals("El estudiante ya tiene 3 préstamos activos", e.getMessage());
    }

    @Test
    @DisplayName("C5: ...D4(F)-8 · préstamo registrado y baja un ejemplar")
    void c5_prestamoExitoso() {
        // Arrange
        libro(2);
        estudiante(Estudiante.ACTIVO);
        when(prestamoRepository.countByEstudianteIdAndEstado(1L, Prestamo.ACTIVO)).thenReturn(2L);
        when(prestamoRepository.save(any(Prestamo.class))).thenAnswer(inv -> inv.getArgument(0));
        // Act
        Prestamo prestamo = servicio.registrarPrestamo(1L, 1L);
        // Assert
        assertEquals(Prestamo.ACTIVO, prestamo.getEstado());
        assertEquals(1, prestamo.getLibro().getEjemplaresDisponibles());
    }
}
