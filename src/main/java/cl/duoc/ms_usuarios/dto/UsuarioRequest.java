package cl.duoc.ms_usuarios.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UsuarioRequest(
        @NotBlank @Pattern(regexp = "\\d{7,8}-[0-9Kk]", message = "debe tener el formato 12345678-9") String rutUsuario,
        @NotNull @Min(18) @Max(120) Integer edad,
        @NotBlank String nombreUsuario,
        @NotBlank String apellidoUsuario,
        @NotBlank @Size(min = 6, message = "debe tener al menos 6 caracteres") String contrasena,
        @NotBlank @Email String correo,
        @NotBlank String telefono,
        @NotBlank String direccion,
        @NotNull Long idRol
) {}
