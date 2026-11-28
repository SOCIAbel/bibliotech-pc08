package upeu.bibliotech_v2.service;

import org.springframework.stereotype.Service;
import upeu.bibliotech_v2.exception.ReglaNegocioException;
import upeu.bibliotech_v2.model.Estudiante;
import upeu.bibliotech_v2.repository.EstudianteRepository;

import java.util.List;

@Service
public class EstudianteService {

    private final EstudianteRepository estudianteRepository;

    public EstudianteService(EstudianteRepository estudianteRepository) {
        this.estudianteRepository = estudianteRepository;
    }

    public List<Estudiante> listar() {
        return estudianteRepository.findAll();
    }

    /** RN-02: DNI obligatorio y único, nombre obligatorio, estado inicial ACTIVO. */
    public Estudiante registrar(Estudiante estudiante) {
        ValidadorEstudiante.validar(estudiante);
        estudiante.setDni(estudiante.getDni().trim());
        if (estudianteRepository.existsByDni(estudiante.getDni())) {
            throw new ReglaNegocioException("Ya existe un estudiante con el DNI " + estudiante.getDni());
        }
        estudiante.setId(null);
        estudiante.setEstado(Estudiante.ACTIVO);
        return estudianteRepository.save(estudiante);
    }
}
