package cl.duoc.ms_usuarios.dto;

public record LoginResponse(
        String token,
        String tipoToken
) {}