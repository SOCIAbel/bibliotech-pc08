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

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * Método del camino básico sobre devolverLibro() (RN-04).
 * Decisiones: D1 ¿el préstamo existe?, D2 ¿está ACTIVO?  V(G) = 2 + 1 = 3.
 */
@DisplayName("Camino básico: devolverLibro() RN-04, V(G)=3")
class DevolverLibroCaminoBasicoTest {

    private PrestamoRepository prestamoRepository;
    private PrestamoService servicio;

    @BeforeEach
    void preparar() {
        prestamoRepository = Mockito.mock(PrestamoRepository.class);
        servicio = new PrestamoService(
                Mockito.mock(EstudianteRepository.class),
                Mockito.mock(LibroRepository.class),
                prestamoRepository);
    }

    private Prestamo prestamo(String estado) {
        Libro libro = new Libro("978-1", "Java", "Autor", 0);
        Estudiante estudiante = new Estudiante("70000001", "Juan", Estudiante.ACTIVO);
        return new Prestamo(estudiante, libro, LocalDate.now(), estado);
    }

    @Test
    @DisplayName("C1: 1-D1(V)-2 · el préstamo no existe")
    void c1_prestamoNoExiste() {
        // Arrange
        when(prestamoRepository.buscarParaActualizar(99L)).thenReturn(Optional.empty());
        // Act + Assert
        assertThrows(RecursoNoEncontradoException.class, () -> servicio.devolverLibro(99L));
    }

    @Test
    @DisplayName("C2: 1-D1(F)-D2(V)-3 · el préstamo ya está DEVUELTO")
    void c2_prestamoYaDevuelto() {
        // Arrange
        when(prestamoRepository.buscarParaActualizar(1L)).thenReturn(Optional.of(prestamo(Prestamo.DEVUELTO)));
        // Act + Assert
        assertThrows(ReglaNegocioException.class, () -> servicio.devolverLibro(1L));
    }

    @Test
    @DisplayName("C3: 1-D1(F)-D2(F)-4 · devolución exitosa, sube un ejemplar")
    void c3_devolucionExitosa() {
        // Arrange
        when(prestamoRepository.buscarParaActualizar(1L)).thenReturn(Optional.of(prestamo(Prestamo.ACTIVO)));
        when(prestamoRepository.save(any(Prestamo.class))).thenAnswer(inv -> inv.getArgument(0));
        // Act
        Prestamo devuelto = servicio.devolverLibro(1L);
        // Assert
        assertEquals(Prestamo.DEVUELTO, devuelto.getEstado());
        assertEquals(1, devuelto.getLibro().getEjemplaresDisponibles());
        assertEquals(Libro.DISPONIBLE, devuelto.getLibro().getEstado());
    }
}
