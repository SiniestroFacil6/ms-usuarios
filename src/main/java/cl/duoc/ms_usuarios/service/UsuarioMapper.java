package cl.duoc.ms_usuarios.service;

import cl.duoc.ms_usuarios.dto.RolResponse;
import cl.duoc.ms_usuarios.dto.UsuarioRequest;
import cl.duoc.ms_usuarios.dto.UsuarioResponse;
import cl.duoc.ms_usuarios.model.Rol;
import cl.duoc.ms_usuarios.model.Usuario;

public final class UsuarioMapper {

    private UsuarioMapper() {
    }

    public static UsuarioResponse toResponse(Usuario usuario) {
        Rol rol = usuario.getRol();
        return new UsuarioResponse(
                usuario.getIdUsuario(),
                usuario.getRutUsuario(),
                usuario.getEdad(),
                usuario.getNombreUsuario(),
                usuario.getApellidoUsuario(),
                usuario.getCorreo(),
                usuario.getTelefono(),
                usuario.getDireccion(),
                usuario.getFechaRegistro(),
                usuario.getEstado(),
                rol != null ? rol.getIdRol() : null,
                rol != null ? rol.getNombre() : null);
    }

    public static Usuario toEntity(UsuarioRequest request) {
        Usuario usuario = new Usuario();
        usuario.setRutUsuario(request.rutUsuario());
        usuario.setEdad(request.edad());
        usuario.setNombreUsuario(request.nombreUsuario());
        usuario.setApellidoUsuario(request.apellidoUsuario());
        usuario.setContrasena(request.contrasena());
        usuario.setCorreo(request.correo());
        usuario.setTelefono(request.telefono());
        usuario.setDireccion(request.direccion());
        return usuario;
    }

    public static RolResponse toRolResponse(Rol rol) {
        return new RolResponse(rol.getIdRol(), rol.getNombre());
    }
}
