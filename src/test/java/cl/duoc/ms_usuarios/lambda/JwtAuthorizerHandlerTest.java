package cl.duoc.ms_usuarios.lambda;

import io.jsonwebtoken.Jwts;
import org.junit.jupiter.api.Test;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JwtAuthorizerHandlerTest {

    private static final String SECRETO = "clave-de-pruebas-con-al-menos-32-caracteres-2026";
    private static final String METHOD_ARN =
            "arn:aws:execute-api:us-east-1:000000000000:abc123/dev/GET/api/v1/denuncias";

    private final JwtAuthorizerHandler handler = new JwtAuthorizerHandler(SECRETO);

    private String token(String secreto, Instant expiracion) {
        SecretKey clave = new SecretKeySpec(secreto.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        return Jwts.builder()
                .subject("admin@siniestrofacil.cl")
                .claim("roles", List.of("ADMIN"))
                .issuedAt(Date.from(Instant.now()))
                .expiration(Date.from(expiracion))
                .signWith(clave)
                .compact();
    }

    private Map<String, Object> evento(String authorization) {
        return Map.of("type", "TOKEN", "authorizationToken", authorization, "methodArn", METHOD_ARN);
    }

    @Test
    @SuppressWarnings("unchecked")
    void tokenValidoGeneraPoliticaAllowParaTodaLaApi() {
        Map<String, Object> respuesta = handler.handleRequest(
                evento("Bearer " + token(SECRETO, Instant.now().plusSeconds(600))), null);

        Map<String, Object> documento = (Map<String, Object>) respuesta.get("policyDocument");
        Map<String, Object> declaracion = ((List<Map<String, Object>>) documento.get("Statement")).get(0);
        Map<String, Object> contexto = (Map<String, Object>) respuesta.get("context");

        assertEquals("admin@siniestrofacil.cl", respuesta.get("principalId"));
        assertEquals("Allow", declaracion.get("Effect"));
        assertEquals("arn:aws:execute-api:us-east-1:000000000000:abc123/dev/*/*", declaracion.get("Resource"));
        assertEquals("ADMIN", contexto.get("roles"));
    }

    @Test
    void tokenFirmadoConOtraClaveEsRechazado() {
        String otroToken = token("otra-clave-distinta-con-mas-de-32-caracteres", Instant.now().plusSeconds(600));

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> handler.handleRequest(evento("Bearer " + otroToken), null));

        assertEquals("Unauthorized", ex.getMessage());
    }

    @Test
    void tokenExpiradoEsRechazado() {
        String expirado = token(SECRETO, Instant.now().minusSeconds(60));

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> handler.handleRequest(evento("Bearer " + expirado), null));

        assertEquals("Unauthorized", ex.getMessage());
    }

    @Test
    void sinTokenEsRechazado() {
        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> handler.handleRequest(evento(""), null));

        assertEquals("Unauthorized", ex.getMessage());
    }

    @Test
    void secretoCortoImpideIniciarElAutorizador() {
        assertThrows(IllegalStateException.class, () -> new JwtAuthorizerHandler("corta"));
    }
}
