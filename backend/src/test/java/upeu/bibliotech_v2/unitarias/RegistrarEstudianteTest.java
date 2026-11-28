package upeu.bibliotech_v2.unitarias;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mockito;
import upeu.bibliotech_v2.exception.DatosInvalidosException;
import upeu.bibliotech_v2.exception.ReglaNegocioException;
import upeu.bibliotech_v2.model.Estudiante;
import upeu.bibliotech_v2.repository.EstudianteRepository;
import upeu.bibliotech_v2.service.EstudianteService;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/** RN-02 Registrar estudiante: DNI obligatorio y único, nombre obligatorio, estado inicial ACTIVO. */
@DisplayName("RN-02 Registrar estudiante")
class RegistrarEstudianteTest {

    private EstudianteRepository estudianteRepository;
    private EstudianteService estudianteService;

    @BeforeEach
    void preparar() {
        estudianteRepository = Mockito.mock(EstudianteRepository.class);
        when(estudianteRepository.save(any(Estudiante.class))).thenAnswer(inv -> inv.getArgument(0));
        estudianteService = new EstudianteService(estudianteRepository);
    }

    @Test
    @DisplayName("Estudiante válido queda ACTIVO aunque se envíe otro estado")
    void estudianteValidoQuedaActivo() {
        // Arrange
        Estudiante estudiante = new Estudiante("70000010", "Ana Torres", Estudiante.INACTIVO);
        // Act
        Estudiante registrado = estudianteService.registrar(estudiante);
        // Assert
        assertEquals(Estudiante.ACTIVO, registrado.getEstado());
        assertTrue(registrado.esActivo());
    }

    @ParameterizedTest(name = "DNI [{0}] es rechazado")
    @NullAndEmptySource
    @ValueSource(strings = {"  "})
    void dniObligatorio(String dni) {
        // Arrange
        Estudiante estudiante = new Estudiante(dni, "Ana Torres", null);
        // Act
        DatosInvalidosException error =
                assertThrows(DatosInvalidosException.class, () -> estudianteService.registrar(estudiante));
        // Assert
        assertEquals("El DNI es obligatorio", error.getMessage());
    }

    @Test
    @DisplayName("DNI duplicado es rechazado")
    void dniDuplicado() {
        // Arrange
        when(estudianteRepository.existsByDni("70000001")).thenReturn(true);
        Estudiante estudiante = new Estudiante("70000001", "Otro", null);
        // Act + Assert
        assertThrows(ReglaNegocioException.class, () -> estudianteService.registrar(estudiante));
    }

    @Test
    @DisplayName("Nombre vacío es rechazado")
    void nombreObligatorio() {
        // Arrange
        Estudiante estudiante = new Estudiante("70000011", " ", null);
        // Act
        DatosInvalidosException error =
                assertThrows(DatosInvalidosException.class, () -> estudianteService.registrar(estudiante));
        // Assert
        assertEquals("El nombre es obligatorio", error.getMessage());
    }

    @Test
    @DisplayName("Estudiante nulo es rechazado")
    void estudianteNulo() {
        assertThrows(DatosInvalidosException.class, () -> estudianteService.registrar(null));
    }
}
