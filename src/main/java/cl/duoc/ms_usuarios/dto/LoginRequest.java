package cl.duoc.ms_usuarios.dto;

import jakarta.validation.constraints.NotBlank;

public record LoginRequest(@NotBlank String correo, @NotBlank String contrasena) {
}
