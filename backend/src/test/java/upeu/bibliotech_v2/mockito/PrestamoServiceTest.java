package upeu.bibliotech_v2.mockito;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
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
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * PrestamoService con repositorios simulados (patrón del ejemplo MatriculaServiceTest, Sesión 3).
 * Caso exitoso: verify(save). Casos de rechazo: verify(never()).save(...).
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("Mockito: PrestamoService")
class PrestamoServiceTest {

    @Mock
    private LibroRepository libroRepository;
    @Mock
    private EstudianteRepository estudianteRepository;
    @Mock
    private PrestamoRepository prestamoRepository;

    @InjectMocks
    private PrestamoService prestamoService;

    private final Libro libro = new Libro("978-1", "Java", "Autor", 2);
    private final Estudiante activo = new Estudiante("70000001", "Juan", Estudiante.ACTIVO);

    @Test
    @DisplayName("Préstamo exitoso: guarda el libro con un ejemplar menos y guarda el préstamo")
    void registrarPrestamoExitoso() {
        // Arrange
        when(libroRepository.buscarParaActualizar(1L)).thenReturn(Optional.of(libro));
        when(estudianteRepository.findById(1L)).thenReturn(Optional.of(activo));
        when(prestamoRepository.countByEstudianteIdAndEstado(1L, Prestamo.ACTIVO)).thenReturn(0L);
        when(prestamoRepository.save(any(Prestamo.class))).thenAnswer(inv -> inv.getArgument(0));
        // Act
        Prestamo prestamo = prestamoService.registrarPrestamo(1L, 1L);
        // Assert
        assertEquals(Prestamo.ACTIVO, prestamo.getEstado());
        assertEquals(1, libro.getEjemplaresDisponibles());
        verify(libroRepository).save(libro);
        verify(prestamoRepository, times(1)).save(any(Prestamo.class));
    }

    @Test
    @DisplayName("Rechazo: libro inexistente, no se consulta al estudiante ni se guarda nada")
    void rechazaLibroInexistente() {
        // Arrange
        when(libroRepository.buscarParaActualizar(9L)).thenReturn(Optional.empty());
        // Act
        assertThrows(RecursoNoEncontradoException.class, () -> prestamoService.registrarPrestamo(1L, 9L));
        // Assert
        verifyNoInteractions(estudianteRepository);
        verify(prestamoRepository, never()).save(any());
        verify(libroRepository, never()).save(any());
    }

    @Test
    @DisplayName("Rechazo: libro sin ejemplares")
    void rechazaSinEjemplares() {
        // Arrange
        when(libroRepository.buscarParaActualizar(1L)).thenReturn(Optional.of(new Libro("978-2", "T", "A", 0)));
        // Act
        assertThrows(ReglaNegocioException.class, () -> prestamoService.registrarPrestamo(1L, 1L));
        // Assert
        verify(prestamoRepository, never()).save(any());
        verify(libroRepository, never()).save(any());
    }

    @Test
    @DisplayName("Rechazo: estudiante inexistente")
    void rechazaEstudianteInexistente() {
        // Arrange
        when(libroRepository.buscarParaActualizar(1L)).thenReturn(Optional.of(libro));
        when(estudianteRepository.findById(5L)).thenReturn(Optional.empty());
        // Act
        assertThrows(ReglaNegocioException.class, () -> prestamoService.registrarPrestamo(5L, 1L));
        // Assert
        verify(prestamoRepository, never()).save(any());
        assertEquals(2, libro.getEjemplaresDisponibles(), "No debe descontar ejemplares");
    }

    @Test
    @DisplayName("Rechazo: estudiante con 3 préstamos activos")
    void rechazaTresPrestamos() {
        // Arrange
        when(libroRepository.buscarParaActualizar(1L)).thenReturn(Optional.of(libro));
        when(estudianteRepository.findById(1L)).thenReturn(Optional.of(activo));
        when(prestamoRepository.countByEstudianteIdAndEstado(1L, Prestamo.ACTIVO)).thenReturn(3L);
        // Act
        assertThrows(ReglaNegocioException.class, () -> prestamoService.registrarPrestamo(1L, 1L));
        // Assert
        verify(prestamoRepository, never()).save(any());
        verify(libroRepository, never()).save(any());
    }

    @Test
    @DisplayName("Devolución exitosa: guarda el libro (+1) y el préstamo DEVUELTO")
    void devolverExitoso() {
        // Arrange
        Prestamo prestamo = new Prestamo(activo, libro, LocalDate.now(), Prestamo.ACTIVO);
        when(prestamoRepository.buscarParaActualizar(7L)).thenReturn(Optional.of(prestamo));
        when(prestamoRepository.save(prestamo)).thenReturn(prestamo);
        // Act
        Prestamo resultado = prestamoService.devolverLibro(7L);
        // Assert
        assertEquals(Prestamo.DEVUELTO, resultado.getEstado());
        assertEquals(3, libro.getEjemplaresDisponibles());
        verify(libroRepository).buscarParaActualizar(any());   // el stock se modifica con bloqueo
        verify(libroRepository).save(libro);
        verify(prestamoRepository).save(prestamo);
    }

    @Test
    @DisplayName("Rechazo de devolución: préstamo ya devuelto no modifica el libro")
    void rechazaDevolucionDuplicada() {
        // Arrange
        Prestamo prestamo = new Prestamo(activo, libro, LocalDate.now(), Prestamo.DEVUELTO);
        when(prestamoRepository.buscarParaActualizar(7L)).thenReturn(Optional.of(prestamo));
        // Act
        assertThrows(ReglaNegocioException.class, () -> prestamoService.devolverLibro(7L));
        // Assert
        verify(libroRepository, never()).save(any());
        verify(prestamoRepository, never()).save(any());
    }

    @Test
    @DisplayName("Listar delega en el repositorio")
    void listar() {
        // Arrange
        when(prestamoRepository.findAll()).thenReturn(List.of());
        // Act
        List<Prestamo> lista = prestamoService.listar();
        // Assert
        assertTrue(lista.isEmpty());
        verify(prestamoRepository).findAll();
    }
}
