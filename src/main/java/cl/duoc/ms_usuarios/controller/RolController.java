package cl.duoc.ms_usuarios.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import cl.duoc.ms_usuarios.dto.RolRequest;
import cl.duoc.ms_usuarios.dto.RolResponse;
import cl.duoc.ms_usuarios.model.Rol;
import cl.duoc.ms_usuarios.service.RolService;
import cl.duoc.ms_usuarios.service.UsuarioMapper;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/roles")
public class RolController {

    private final RolService rolService;

    public RolController(RolService rolService) {
        this.rolService = rolService;
    }

    @GetMapping
    public ResponseEntity<List<RolResponse>> obtenerRoles() {
        return ResponseEntity.ok(rolService.obtenerRoles().stream()
                .map(UsuarioMapper::toRolResponse)
                .toList());
    }

    @GetMapping("/{idRol}")
    public ResponseEntity<RolResponse> obtenerPorId(@PathVariable Long idRol) {
        return rolService.obtenerPorId(idRol)
                .map(UsuarioMapper::toRolResponse)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<RolResponse> crearRol(@Valid @RequestBody RolRequest request) {
        Rol rol = new Rol();
        rol.setNombre(request.nombre());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(UsuarioMapper.toRolResponse(rolService.crearRol(rol)));
    }

    @PutMapping("/{idRol}")
    public ResponseEntity<RolResponse> modificarRol(@PathVariable Long idRol,
                                                    @Valid @RequestBody RolRequest request) {
        Rol rol = new Rol();
        rol.setNombre(request.nombre());
        return ResponseEntity.ok(UsuarioMapper.toRolResponse(rolService.modificarRol(rol, idRol)));
    }

    @DeleteMapping("/{idRol}")
    public ResponseEntity<Void> eliminarRol(@PathVariable Long idRol) {
        rolService.eliminarRol(idRol);
        return ResponseEntity.noContent().build();
    }
}
