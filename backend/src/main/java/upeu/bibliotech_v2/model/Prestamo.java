package upeu.bibliotech_v2.model;

import jakarta.persistence.*;
import java.time.LocalDate;


@Entity
@Table(name = "prestamos")
public class Prestamo {

    public static final String ACTIVO = "ACTIVO";
    public static final String DEVUELTO = "DEVUELTO";
    /** RN-05: días que el estudiante tiene para devolver el libro. */
    public static final int PLAZO_DIAS = 7;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // LAZY: el libro se carga con bloqueo recién cuando se va a modificar (ver PrestamoService)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "estudiante_id")
    private Estudiante estudiante;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "libro_id")
    private Libro libro;

    private LocalDate fechaPrestamo;

    /** RN-05: fecha límite de devolución; si pasa y el préstamo sigue ACTIVO, está vencido. */
    private LocalDate fechaVencimiento;

    private String estado;

    public Prestamo() {
    }

    public Prestamo(Estudiante estudiante, Libro libro,
                    LocalDate fechaPrestamo, String estado) {
        this.estudiante = estudiante;
        this.libro = libro;
        this.fechaPrestamo = fechaPrestamo;
        this.fechaVencimiento = fechaPrestamo == null ? null : fechaPrestamo.plusDays(PLAZO_DIAS);
        this.estado = estado;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Estudiante getEstudiante() {
        return estudiante;
    }

    public void setEstudiante(Estudiante estudiante) {
        this.estudiante = estudiante;
    }

    public Libro getLibro() {
        return libro;
    }

    public void setLibro(Libro libro) {
        this.libro = libro;
    }

    public LocalDate getFechaPrestamo() {
        return fechaPrestamo;
    }

    public void setFechaPrestamo(LocalDate fechaPrestamo) {
        this.fechaPrestamo = fechaPrestamo;
    }

    public LocalDate getFechaVencimiento() {
        return fechaVencimiento;
    }

    public void setFechaVencimiento(LocalDate fechaVencimiento) {
        this.fechaVencimiento = fechaVencimiento;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }
}