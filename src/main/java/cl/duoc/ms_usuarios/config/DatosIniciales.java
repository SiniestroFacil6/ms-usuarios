package cl.duoc.ms_usuarios.config;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import cl.duoc.ms_usuarios.model.Rol;
import cl.duoc.ms_usuarios.repository.RolRepository;

@Component
public class DatosIniciales implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DatosIniciales.class);
    private static final List<String> ROLES = List.of("ASEGURADO", "TALLER", "ADMIN");

    private final RolRepository rolRepository;

    public DatosIniciales(RolRepository rolRepository) {
        this.rolRepository = rolRepository;
    }

    @Override
    public void run(ApplicationArguments args) {
        for (String nombre : ROLES) {
            if (!rolRepository.existsByNombre(nombre)) {
                Rol rol = new Rol();
                rol.setNombre(nombre);
                rolRepository.save(rol);
                log.info("Rol {} creado", nombre);
            }
        }
    }
}
