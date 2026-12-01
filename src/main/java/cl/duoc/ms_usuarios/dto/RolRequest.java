package cl.duoc.ms_usuarios.dto;

import jakarta.validation.constraints.NotBlank;

public record RolRequest(
        @NotBlank String nombre
) {}
