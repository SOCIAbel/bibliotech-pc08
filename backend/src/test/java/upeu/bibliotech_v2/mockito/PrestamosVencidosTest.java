package upeu.bibliotech_v2.mockito;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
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
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/**
 * RN-05 · Restricción por préstamos vencidos (práctica calificada de integración continua).
 * Un estudiante con algún préstamo ACTIVO cuya fecha de vencimiento ya pasó no puede solicitar otro.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("RN-05: restricción por préstamos vencidos")
class PrestamosVencidosTest {

    @Mock
    private LibroRepository libroRepository;
    @Mock
    private EstudianteRepository estudianteRepository;
    @Mock
    private PrestamoRepository prestamoRepository;

    @InjectMocks
    private PrestamoService prestamoService;

    private final Libro libro = new Libro("978-1", "Effective Java", "Bloch", 2);
    private final Estudiante estudiante = new Estudiante("70000001", "Juan Perez", Estudiante.ACTIVO);

    @Test
    @DisplayName("Válido: sin préstamos vencidos se registra el préstamo y vence en 7 días")
    void sinPrestamosVencidosRegistraElPrestamo() {
        // Arrange
        LocalDate hoy = LocalDate.now();
        when(libroRepository.buscarParaActualizar(1L)).thenReturn(Optional.of(libro));
        when(estudianteRepository.findById(1L)).thenReturn(Optional.of(estudiante));
        when(prestamoRepository.existsByEstudianteIdAndEstadoAndFechaVencimientoBefore(1L, Prestamo.ACTIVO, hoy))
                .thenReturn(false);
        when(prestamoRepository.countByEstudianteIdAndEstado(1L, Prestamo.ACTIVO)).thenReturn(1L);
        when(prestamoRepository.save(any(Prestamo.class))).thenAnswer(inv -> inv.getArgument(0));

        // Act
        Prestamo prestamo = prestamoService.registrarPrestamo(1L, 1L);

        // Assert
        assertEquals(Prestamo.ACTIVO, prestamo.getEstado());
        assertEquals(hoy, prestamo.getFechaPrestamo());
        assertEquals(hoy.plusDays(Prestamo.PLAZO_DIAS), prestamo.getFechaVencimiento());
        assertEquals(1, libro.getEjemplaresDisponibles());
        verify(prestamoRepository).save(any(Prestamo.class));
    }

    @Test
    @DisplayName("Inválido: con un préstamo vencido se rechaza y no se guarda nada")
    void conPrestamoVencidoSeRechaza() {
        // Arrange
        LocalDate hoy = LocalDate.now();
        when(libroRepository.buscarParaActualizar(1L)).thenReturn(Optional.of(libro));
        when(estudianteRepository.findById(1L)).thenReturn(Optional.of(estudiante));
        when(prestamoRepository.existsByEstudianteIdAndEstadoAndFechaVencimientoBefore(1L, Prestamo.ACTIVO, hoy))
                .thenReturn(true);

        // Act
        ReglaNegocioException error = assertThrows(ReglaNegocioException.class,
                () -> prestamoService.registrarPrestamo(1L, 1L));

        // Assert
        assertEquals("El estudiante tiene préstamos vencidos: debe devolverlos antes de solicitar otro",
                error.getMessage());
        assertEquals(2, libro.getEjemplaresDisponibles(), "no debe descontarse ningún ejemplar");
        verify(libroRepository, never()).save(any());
        verify(prestamoRepository, never()).save(any());
    }

    @Test
    @DisplayName("Inválido: la restricción por vencidos se aplica antes que el límite de 3 préstamos")
    void vencidosSeValidaAntesDelLimite() {
        // Arrange
        when(libroRepository.buscarParaActualizar(1L)).thenReturn(Optional.of(libro));
        when(estudianteRepository.findById(1L)).thenReturn(Optional.of(estudiante));
        when(prestamoRepository.existsByEstudianteIdAndEstadoAndFechaVencimientoBefore(
                anyLong(), anyString(), any(LocalDate.class))).thenReturn(true);

        // Act
        assertThrows(ReglaNegocioException.class, () -> prestamoService.registrarPrestamo(1L, 1L));

        // Assert: ni siquiera se cuentan los préstamos activos
        verify(prestamoRepository, never()).countByEstudianteIdAndEstado(anyLong(), anyString());
    }

    @Test
    @DisplayName("El préstamo calcula su fecha de vencimiento: fecha de préstamo + 7 días")
    void fechaVencimientoEsSieteDiasDespues() {
        // Arrange
        LocalDate fecha = LocalDate.of(2026, 11, 28);
        // Act
        Prestamo prestamo = new Prestamo(estudiante, libro, fecha, Prestamo.ACTIVO);
        // Assert
        assertEquals(LocalDate.of(2026, 12, 5), prestamo.getFechaVencimiento());
    }
}
