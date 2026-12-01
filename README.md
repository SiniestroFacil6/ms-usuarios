# ms-usuarios

Microservicio del sistema **SiniestroFácil** encargado de los usuarios, los roles y la emisión de tokens JWT. Además publica el **Lambda Authorizer** (`autorizadorJwt`) que usan los API Gateway de todos los microservicios para validar el token antes de que la petición llegue al backend.

**Versión:** 2.0.0

## Arquitectura de autenticación

```
1. Login
Cliente ──x-api-key──► API Gateway ms-usuarios ──► Lambda ms-usuarios ──► { token JWT HS256 }

2. Petición protegida (cualquier microservicio)
Cliente ──x-api-key + Authorization: Bearer <token>──► API Gateway del microservicio
                                                              │
                                                              ▼
                                               Lambda Authorizer (autorizadorJwt)
                                               valida firma, expiración y roles
                                                │                         │
                                          token válido              token inválido
                                                ▼                         ▼
                                     Lambda del microservicio       401 Unauthorized
```

| Capa | Qué valida | Respuesta si falla |
|---|---|---|
| API Gateway (API key + plan de uso) | Que el cliente esté autorizado a usar la API y no exceda 10 req/s | 403 / 429 |
| Lambda Authorizer | Firma HS256 con `JWT_SECRET`, expiración y roles del token | 401 |
| Spring Security (cada microservicio) | Vuelve a validar el JWT y aplica los roles por endpoint (`ADMIN`) | 401 / 403 |

El authorizer devuelve una política *Allow* para toda la API (`<api>/<stage>/*/*`), que API Gateway guarda en caché 5 minutos por token, y pasa `usuario` y `roles` como contexto.

## Stack

Java 21 · Spring Boot 4 (Web MVC, Data JPA, Validation, Security, OAuth2 Resource Server, Actuator) · JJWT 0.12 · MySQL 8 / H2 · springdoc-openapi · aws-serverless-java-container · Docker · Serverless Framework 3 · GitHub Actions

## Estructura por capas

```
src/main/java/cl/duoc/ms_usuarios
├── config/       SecurityConfig, DatosIniciales
├── controller/   UsuarioController, RolController
├── dto/          UsuarioRequest/Response, RolRequest/Response, LoginRequest/Response, ErrorResponse
├── exception/    GlobalExceptionHandler
├── lambda/       StreamLambdaHandler (API), JwtAuthorizerHandler (Lambda Authorizer)
├── model/        Usuario (N) ──> (1) Rol
├── repository/   UsuarioRepository, RolRepository
└── service/      UsuarioService, RolService, JwtService, UsuarioDetailsService, UsuarioMapper
```

Roles creados al iniciar por `DatosIniciales` (MySQL y H2): `1 ASEGURADO`, `2 TALLER`, `3 ADMIN`.

## Endpoints

| Método | Ruta | Acceso | Respuesta |
|---|---|---|---|
| `POST` | `/api/v1/usuarios` | público | `201` usuario creado |
| `POST` | `/api/v1/usuarios/login` | público | `200 {"token": "...", "tipoToken": "Bearer"}` / `401` |
| `GET` | `/api/v1/usuarios` | token | `200` |
| `GET` | `/api/v1/usuarios/{id}` · `/rut/{rut}` · `/correo/{correo}` | token | `200` / `404` |
| `PUT` | `/api/v1/usuarios/{id}` | token | `200` |
| `DELETE` | `/api/v1/usuarios/{id}` | token | `204` |
| `PATCH` | `/api/v1/usuarios/{id}/estado?estado=false` | `ADMIN` | `200` |
| `GET` `POST` `PUT` `DELETE` | `/api/v1/roles` | token | |
| `GET` | `/actuator/health` | público | `200` |

Registro:

```json
{
  "rutUsuario": "12345678-9",
  "edad": 30,
  "nombreUsuario": "Juan",
  "apellidoUsuario": "Pérez",
  "contrasena": "clave-segura",
  "correo": "juan@siniestrofacil.cl",
  "telefono": "912345678",
  "direccion": "Santiago",
  "idRol": 3
}
```

Las respuestas nunca incluyen la contraseña. Un usuario deshabilitado (`estado=false`) no puede iniciar sesión.

## Configuración

| Variable | Por defecto | Uso |
|---|---|---|
| `DB_HOST` / `DB_PORT` | `localhost` / `3307` | MySQL local |
| `DB_USERNAME` / `DB_PASSWORD` | `root` / `root` | Credenciales MySQL |
| `JWT_SECRET` | clave de desarrollo | Firma de los tokens; debe ser igual en todos los microservicios y en el authorizer |
| `SPRING_PROFILES_ACTIVE` | — | `aws` en Lambda |

## Ejecución local

```bash
docker run -d --name mysql-usuarios -p 3307:3306 \
  -e MYSQL_ROOT_PASSWORD=root -e MYSQL_DATABASE=db_usuarios mysql:8.0

./mvnw clean package
java -jar target/ms-usuarios.jar
```

Las pruebas (`./mvnw test`) usan H2 en memoria y no necesitan MySQL.

## Docker

```bash
docker build -t ms-usuarios .
docker run -p 8082:8082 -e DB_HOST=host.docker.internal -e DB_PORT=3307 ms-usuarios
```

Imagen multi-etapa con capas de Spring Boot, JRE 21, usuario sin privilegios y `HEALTHCHECK` por TCP al puerto 8082 (compatible con el stack de Docker Swarm de `ms-talleres/swarm`).

## Pipeline CI/CD

`.github/workflows/ci-cd.yml`

| Etapa | Cuándo | Qué hace |
|---|---|---|
| 1. Integración continua | PR a `develop`/`main` y push a `main` | JUnit con resumen, `.jar` + `.zip`, hadolint, imagen Docker, Trivy, GHCR (solo `main`) |
| 2. Despliegue | push a `main` | Serverless Framework: Lambda de la API, Lambda Authorizer, API Gateway con API key y permiso para que las otras APIs usen el authorizer |
| 3. Verificación | push a `main` | 403 sin API key, 401 sin token, 401 con token falsificado, registro + login + acceso con token |

### Secrets del repositorio

| Secret | Descripción |
|---|---|
| `AWS_ACCESS_KEY_ID`, `AWS_SECRET_ACCESS_KEY`, `AWS_SESSION_TOKEN` | Credenciales de AWS Academy (se renuevan en cada sesión del laboratorio) |
| `USUARIOS_API_KEY` | API key del API Gateway de ms-usuarios (mínimo 20 caracteres) |
| `JWT_SECRET` | Clave de firma de los tokens (mínimo 32 caracteres), la misma que usan los demás microservicios |

El número de cuenta de AWS no se versiona: `serverless.yml` arma el ARN del rol con `${aws:accountId}` al desplegar.

## Uso del Lambda Authorizer desde otro microservicio

ms-usuarios debe desplegarse primero. Luego, en el `serverless.yml` del otro microservicio:

```yaml
custom:
  autorizadorJwt:
    arn: arn:aws:lambda:${aws:region}:${aws:accountId}:function:ms-usuarios-${sls:stage}-autorizadorJwt
    type: token
    identitySource: method.request.header.Authorization
    resultTtlInSeconds: 300

functions:
  api:
    events:
      - http:
          path: /{proxy+}
          method: any
          private: true
          authorizer: ${self:custom.autorizadorJwt}
```

El permiso para invocarlo desde otras APIs de la misma cuenta ya lo crea este repositorio (`PermisoAutorizadorParaOtrasApis`).

## Flujo de ramas y versiones

- `feature/*` → PR a `develop` → PR `develop` → `main` (`release: ...`).
- Commits con *Conventional Commits* (`feat`, `fix`, `build`, `ci`, `docs`, `test`, `refactor`, `chore`).
- Versionado semántico con tags `vMAJOR.MINOR.PATCH` en `main`.
