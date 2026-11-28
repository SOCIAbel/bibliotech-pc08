package upeu.bibliotech_v2.service;

import upeu.bibliotech_v2.exception.DatosInvalidosException;
import upeu.bibliotech_v2.model.Estudiante;

/** RN-02: validaciones de formato de un estudiante (sin acceso a base de datos). */
public final class ValidadorEstudiante {

    private ValidadorEstudiante() {
    }

    public static void validar(Estudiante estudiante) {
        if (estudiante == null) {
            throw new DatosInvalidosException("Los datos del estudiante son obligatorios");
        }
        if (ValidadorLibro.estaVacio(estudiante.getDni())) {
            throw new DatosInvalidosException("El DNI es obligatorio");
        }
        if (ValidadorLibro.estaVacio(estudiante.getNombre())) {
            throw new DatosInvalidosException("El nombre es obligatorio");
        }
    }
}
