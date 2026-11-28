package upeu.bibliotech_v2.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import upeu.bibliotech_v2.exception.RecursoNoEncontradoException;
import upeu.bibliotech_v2.exception.ReglaNegocioException;
import upeu.bibliotech_v2.model.Estudiante;
import upeu.bibliotech_v2.model.Libro;
import upeu.bibliotech_v2.model.Prestamo;
import upeu.bibliotech_v2.repository.EstudianteRepository;
import upeu.bibliotech_v2.repository.LibroRepository;
import upeu.bibliotech_v2.repository.PrestamoRepository;

import java.time.LocalDate;
import java.util.List;

@Service
public class PrestamoService {

    public static final int MAXIMO_PRESTAMOS_ACTIVOS = 3;

    private final EstudianteRepository estudianteRepository;
    private final LibroRepository libroRepository;
    private final PrestamoRepository prestamoRepository;

    public PrestamoService(
            EstudianteRepository estudianteRepository,
            LibroRepository libroRepository,
            PrestamoRepository prestamoRepository) {
        this.estudianteRepository = estudianteRepository;
        this.libroRepository = libroRepository;
        this.prestamoRepository = prestamoRepository;
    }

    public List<Prestamo> listar() {
        return prestamoRepository.findAll();
    }

    /**
     * RN-03: registra un préstamo. Decisiones en orden: D1 libro existe,
     * D2 hay ejemplares, D3 estudiante ACTIVO, D4 menos de 3 préstamos activos.
     * RN-05 (sin préstamos vencidos) se valida en {@link #verificarSinPrestamosVencidos}.
     */
    @Transactional
    public Prestamo registrarPrestamo(Long estudianteId, Long libroId) {
        Libro libro = libroRepository.buscarParaActualizar(libroId).orElse(null);          // 1
        if (libro == null) {                                                               // D1
            throw new RecursoNoEncontradoException("El libro no existe");                  // 2
        }
        if (libro.getEjemplaresDisponibles() <= 0) {                                       // D2
            throw new ReglaNegocioException("El libro no tiene ejemplares disponibles");   // 3
        }
        Estudiante estudiante = estudianteRepository.findById(estudianteId)                // 4
                .filter(Estudiante::esActivo).orElse(null);
        if (estudiante == null) {                                                          // D3
            throw new ReglaNegocioException("El estudiante no existe o no está ACTIVO");   // 5
        }
        verificarSinPrestamosVencidos(estudianteId);                                       // RN-05
        long activos = prestamoRepository.countByEstudianteIdAndEstado(estudianteId, Prestamo.ACTIVO); // 6
        if (activos >= MAXIMO_PRESTAMOS_ACTIVOS) {                                         // D4
            throw new ReglaNegocioException("El estudiante ya tiene 3 préstamos activos"); // 7
        }
        libro.setEjemplaresDisponibles(libro.getEjemplaresDisponibles() - 1);              // 8
        libroRepository.save(libro);
        return prestamoRepository.save(
                new Prestamo(estudiante, libro, LocalDate.now(), Prestamo.ACTIVO));
    }

    /**
     * RN-05: un estudiante con préstamos vencidos (ACTIVO y fecha de vencimiento anterior a hoy)
     * no puede solicitar otro préstamo. Un préstamo que vence hoy todavía no está vencido.
     */
    private void verificarSinPrestamosVencidos(Long estudianteId) {
        LocalDate hoy = LocalDate.now().plusDays(1); // ERROR CONTROLADO: cuenta como vencido lo que vence hoy
        if (prestamoRepository.existsByEstudianteIdAndEstadoAndFechaVencimientoBefore(
                estudianteId, Prestamo.ACTIVO, hoy)) {
            throw new ReglaNegocioException(
                    "El estudiante tiene préstamos vencidos: debe devolverlos antes de solicitar otro");
        }
    }

    /**
     * RN-04: devuelve un libro. Decisiones: D1 el préstamo existe, D2 está ACTIVO.
     */
    @Transactional
    public Prestamo devolverLibro(Long prestamoId) {
        Prestamo prestamo = prestamoRepository.buscarParaActualizar(prestamoId).orElse(null); // 1
        if (prestamo == null) {                                                            // D1
            throw new RecursoNoEncontradoException("El préstamo no existe");               // 2
        }
        if (!Prestamo.ACTIVO.equals(prestamo.getEstado())) {                               // D2
            throw new ReglaNegocioException("El préstamo ya fue devuelto");                // 3
        }
        Libro libro = libroRepository.buscarParaActualizar(prestamo.getLibro().getId())    // 4
                .orElse(prestamo.getLibro());
        libro.setEjemplaresDisponibles(libro.getEjemplaresDisponibles() + 1);
        libroRepository.save(libro);
        prestamo.setEstado(Prestamo.DEVUELTO);
        return prestamoRepository.save(prestamo);
    }
}
