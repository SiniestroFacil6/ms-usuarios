package cl.duoc.ms_usuarios.dto;

import java.time.LocalDateTime;

public record UsuarioResponse(
        Long idUsuario,
        String rutUsuario,
        Integer edad,
        String nombreUsuario,
        String apellidoUsuario,
        String correo,
        String telefono,
        String direccion,
        LocalDateTime fechaRegistro,
        Boolean estado,
        Long idRol,
        String nombreRol
) {}