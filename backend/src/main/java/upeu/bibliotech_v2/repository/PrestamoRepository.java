package upeu.bibliotech_v2.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import upeu.bibliotech_v2.model.Prestamo;

import java.time.LocalDate;
import java.util.Optional;

public interface PrestamoRepository extends JpaRepository<Prestamo, Long> {
    long countByEstudianteIdAndEstado(Long estudianteId, String estado);

    /** RN-05: ¿el estudiante tiene algún préstamo en ese estado que venció antes de la fecha dada? */
    boolean existsByEstudianteIdAndEstadoAndFechaVencimientoBefore(Long estudianteId, String estado, LocalDate fecha);

    /** Lee el préstamo con bloqueo pesimista: dos devoluciones simultáneas no pueden sumar dos ejemplares. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Prestamo p where p.id = :id")
    Optional<Prestamo> buscarParaActualizar(@Param("id") Long id);
}
