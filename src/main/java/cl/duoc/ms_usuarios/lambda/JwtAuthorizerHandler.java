package cl.duoc.ms_usuarios.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class JwtAuthorizerHandler implements RequestHandler<Map<String, Object>, Map<String, Object>> {

    static final String NO_AUTORIZADO = "Unauthorized";

    private static final String PREFIJO_BEARER = "Bearer ";
    private static final int LARGO_MINIMO_SECRETO = 32;

    private final SecretKey clave;

    public JwtAuthorizerHandler() {
        this(System.getenv("JWT_SECRET"));
    }

    JwtAuthorizerHandler(String secreto) {
        if (secreto == null || secreto.length() < LARGO_MINIMO_SECRETO) {
            throw new IllegalStateException("JWT_SECRET no esta configurado o tiene menos de 32 caracteres");
        }
        this.clave = new SecretKeySpec(secreto.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    }

    @Override
    public Map<String, Object> handleRequest(Map<String, Object> evento, Context context) {
        String token = extraerToken(evento.get("authorizationToken"));
        String methodArn = String.valueOf(evento.get("methodArn"));

        Claims claims;
        try {
            claims = Jwts.parser()
                    .verifyWith(clave)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
        } catch (JwtException | IllegalArgumentException e) {
            registrar(context, "Token rechazado: " + e.getClass().getSimpleName());
            throw new RuntimeException(NO_AUTORIZADO);
        }

        List<String> roles = extraerRoles(claims.get("roles"));
        registrar(context, "Token valido para " + claims.getSubject() + " con roles " + roles);
        return politica(claims.getSubject(), recursoDeLaApi(methodArn), roles);
    }

    private String extraerToken(Object cabecera) {
        if (!(cabecera instanceof String valor) || valor.isBlank()) {
            throw new RuntimeException(NO_AUTORIZADO);
        }
        String token = valor.startsWith(PREFIJO_BEARER) ? valor.substring(PREFIJO_BEARER.length()) : valor;
        return token.trim();
    }

    private List<String> extraerRoles(Object valor) {
        if (valor instanceof List<?> lista) {
            return lista.stream().map(String::valueOf).toList();
        }
        return valor == null ? List.of() : List.of(String.valueOf(valor));
    }

    static String recursoDeLaApi(String methodArn) {
        String[] partes = methodArn.split("/");
        if (partes.length < 2) {
            return methodArn;
        }
        return partes[0] + "/" + partes[1] + "/*/*";
    }

    private Map<String, Object> politica(String usuario, String recurso, List<String> roles) {
        Map<String, Object> declaracion = new HashMap<>();
        declaracion.put("Action", "execute-api:Invoke");
        declaracion.put("Effect", "Allow");
        declaracion.put("Resource", recurso);

        Map<String, Object> documento = new HashMap<>();
        documento.put("Version", "2012-10-17");
        documento.put("Statement", List.of(declaracion));

        Map<String, Object> contexto = new HashMap<>();
        contexto.put("usuario", usuario);
        contexto.put("roles", String.join(",", roles));

        Map<String, Object> respuesta = new HashMap<>();
        respuesta.put("principalId", usuario);
        respuesta.put("policyDocument", documento);
        respuesta.put("context", contexto);
        return respuesta;
    }

    private void registrar(Context context, String mensaje) {
        if (context != null && context.getLogger() != null) {
            context.getLogger().log(mensaje);
        }
    }
}
