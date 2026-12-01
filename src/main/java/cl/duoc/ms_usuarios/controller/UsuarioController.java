package cl.duoc.ms_usuarios.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import cl.duoc.ms_usuarios.dto.LoginRequest;
import cl.duoc.ms_usuarios.dto.LoginResponse;
import cl.duoc.ms_usuarios.dto.UsuarioRequest;
import cl.duoc.ms_usuarios.dto.UsuarioResponse;
import cl.duoc.ms_usuarios.model.Usuario;
import cl.duoc.ms_usuarios.service.JwtService;
import cl.duoc.ms_usuarios.service.UsuarioMapper;
import cl.duoc.ms_usuarios.service.UsuarioService;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/usuarios")
public class UsuarioController {

    private final UsuarioService usuarioService;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    public UsuarioController(UsuarioService usuarioService,
                             AuthenticationManager authenticationManager,
                             JwtService jwtService) {
        this.usuarioService = usuarioService;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
    }

    @GetMapping
    public ResponseEntity<List<UsuarioResponse>> obtenerUsuarios() {
        return ResponseEntity.ok(usuarioService.obtenerUsuarios().stream()
                .map(UsuarioMapper::toResponse)
                .toList());
    }

    @GetMapping("/{idUsuario}")
    public ResponseEntity<UsuarioResponse> obtenerPorId(@PathVariable Long idUsuario) {
        return usuarioService.obtenerPorId(idUsuario)
                .map(UsuarioMapper::toResponse)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/rut/{rutUsuario}")
    public ResponseEntity<UsuarioResponse> obtenerPorRut(@PathVariable String rutUsuario) {
        return usuarioService.obtenerPorRut(rutUsuario)
                .map(UsuarioMapper::toResponse)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/correo/{correo}")
    public ResponseEntity<UsuarioResponse> obtenerPorCorreo(@PathVariable String correo) {
        return usuarioService.obtenerPorCorreo(correo)
                .map(UsuarioMapper::toResponse)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.correo(), request.contrasena()));

        Usuario usuarioEncontrado = usuarioService.obtenerPorCorreo(request.correo())
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado"));

        return ResponseEntity.ok(new LoginResponse(jwtService.generarToken(usuarioEncontrado), "Bearer"));
    }

    @PostMapping
    public ResponseEntity<UsuarioResponse> registrarUsuario(@Valid @RequestBody UsuarioRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(UsuarioMapper.toResponse(usuarioService.registrarUsuario(request)));
    }

    @PutMapping("/{idUsuario}")
    public ResponseEntity<UsuarioResponse> actualizarUsuario(@Valid @RequestBody UsuarioRequest request,
                                                             @PathVariable Long idUsuario) {
        Usuario actualizado = usuarioService.actualizarUsuario(UsuarioMapper.toEntity(request), idUsuario);
        return ResponseEntity.ok(UsuarioMapper.toResponse(actualizado));
    }

    @DeleteMapping("/{idUsuario}")
    public ResponseEntity<Void> eliminarUsuario(@PathVariable Long idUsuario) {
        usuarioService.eliminarUsuario(idUsuario);
        return ResponseEntity.noContent().build();
    }

    @PreAuthorize("hasAuthority('ADMIN')")
    @PatchMapping("/{idUsuario}/estado")
    public ResponseEntity<UsuarioResponse> cambiarEstadoUsuario(@PathVariable Long idUsuario,
                                                                @RequestParam Boolean estado) {
        return ResponseEntity.ok(UsuarioMapper.toResponse(usuarioService.cambiarEstadoUsuario(idUsuario, estado)));
    }
}
