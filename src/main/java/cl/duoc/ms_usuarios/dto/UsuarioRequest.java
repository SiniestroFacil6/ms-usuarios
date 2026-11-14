package cl.duoc.ms_usuarios.dto;

public record UsuarioRequest(
        String rutUsuario,
        Integer edad,
        String nombreUsuario,
        String apellidoUsuario,
        String contrasena,
        String correo,
        String telefono,
        String direccion,
        Long idRol
) {}

