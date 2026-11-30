package upeu.bibliotech_v2.service;

import upeu.bibliotech_v2.exception.DatosInvalidosException;
import upeu.bibliotech_v2.model.Estudiante;

import java.util.regex.Pattern;

/** RN-02: validaciones de formato de un estudiante (sin acceso a base de datos). */
public final class ValidadorEstudiante {

    /** A05: lista blanca. Un DNI peruano son exactamente 8 dígitos; cualquier otro carácter se rechaza. */
    private static final Pattern DNI = Pattern.compile("\\d{8}");

    private ValidadorEstudiante() {
    }

    public static void validar(Estudiante estudiante) {
        if (estudiante == null) {
            throw new DatosInvalidosException("Los datos del estudiante son obligatorios");
        }
        if (ValidadorLibro.estaVacio(estudiante.getDni())) {
            throw new DatosInvalidosException("El DNI es obligatorio");
        }
        if (!DNI.matcher(estudiante.getDni().trim()).matches()) {
            throw new DatosInvalidosException("El DNI debe tener exactamente 8 dígitos");
        }
        if (ValidadorLibro.estaVacio(estudiante.getNombre())) {
            throw new DatosInvalidosException("El nombre es obligatorio");
        }
        ValidadorLibro.validarLongitud(estudiante.getNombre(), "El nombre");
    }
}
