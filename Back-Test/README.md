# Middleware

## Descripción General
Middleware que centraliza la autenticación de peticiones mediante **JSON Web Tokens (JWT)**. Actúa como punto de entrada único: intercepta todas las solicitudes, valida el token y, si es correcto, redirige la petición a una URL destino definida en entorno. Expone un endpoint para la generación de nuevos JWT a partir de credenciales almacenadas en **PostgreSQL**, e integra **Micrometer + Prometheus** para la monitorización de métricas operacionales. Los secretos y credenciales sensibles se almacenan cifrados con **Jasypt**.

## Nota General
El sistema ya cuenta con una clase `main` bajo el nombre `MiddlewareApplication`.

---

## Requerimientos Funcionales

| ID    | Descripción                                                                                                                                                                              | 
|-------|------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| RF-01 | Interceptar todas las peticiones HTTP entrantes, excepto `/api/v1/mdl/auth/**` y `/actuator/**`.                                                                                         | 
| RF-02 | Extraer el token JWT del encabezado `Authorization: Bearer <token>`.                                                                                                                     | 
| RF-03 | Validar firma, expiración y estructura del token JWT.                                                                                                                                    | 
| RF-04 | Si el token es válido, redirigir (HTTP 302) a `TARGET_URL + path original + query params + body`.                                                                                        | 
| RF-05 | Si el token es inválido/ausente, responder con `401 Unauthorized` y mensaje JSON estructurado.                                                                                           | 
| RF-06 | Exponer `POST /api/v1/mdl/auth/login` para autenticar usuarios contra tabla `users` en PostgreSQL y si toda validacion es correcta, generar un JWT para access token y otro refresh token | 
| RF-07 | Verificar contraseñas con BCrypt.                                                                                                                                                        | 
| RF-08 | Todo JWT generado debe incluir claims: `sub`, `roles`, `iat`, `exp`.                                                                                                                     | 
| RF-09 | La expiración del token debe ser configurable mediante variable de entorno `JWT_EXPIRATION_MS` para access token y `JWT_RT_EXPIRATION_MS` para refresh token.                            | 
| RF-10 | Exponer métricas en `/actuator/prometheus`: contadores de validación y latencia.                                                                                                         | 
| RF-11 | Soportar valores sensibles cifrados con Jasypt en variables de entorno.                                                                                                                  | 
| RF-12 | Configurar HikariCP exclusivamente desde clase Java usando variables de entorno.                                                                                                         |
| RF-13 | Si durante las respuestas `401 Unauthorized` es `>= 3` se debera bloquear a esa IP durante un tiempo determinado en milisegundos desde una variable de entorno `JWT_TIME_EXCEPTION_BAN`  |
| RF-14 | Generar un token de refresco con una vida útil de 7 días.                                                                                                                                |
| RF-15 | Almacenar el refreshToken en Redis con clave única y TTL (Time to Live).                                                                                                                 |
| RF-16 | Generar cualquier token bajo el algoritmo RS256                                                                                                                                          |
| RF-17 | Exponer `POST /api/v1/mdl/auth/refresh` para realizar un proceso de refresh token, donde `refresh token` se invalida y se almacena como revocado                                         |
| RF-18 | Al momento de generar algun `token` o solicitar un `refresh` es necesario devolver ambos tokens en la respuesta (ej: accessToken en `Authorization header`, refreshToken en `Set-Cookie`) |
| RF-19 | Exponer `POST /api/v1/mdl/auth/revoke` revocar un refreshToken específico (ej: al hacer logout) y marcar el refreshToken como revocado en Redis (clave: revoked_refresh_tokens:{token})  |
| RF-20 | Validar accessToken en cada solicitud protegida: Verificar firma, expiración y roles.                                                                                                    |
| RF-21 | Validar refreshToken en el endpoint de refresco: Verificar firma, expiración y estado (no revocado).                                                                                     |
| RF-22 | Validar el origen de la solicitud (Origin header) para evitar ataques CSRF.                                                                                                              |
| RF-23 | Usar SameSite=Strict y HttpOnly en cookies de refreshToken                                                                                                                               |


---

## Requerimientos No Funcionales

| ID     | Descripción                                                                                        | Categoría      |
|--------|----------------------------------------------------------------------------------------------------|----------------|
| RNF-00 | Todo paquete esta bajo `com.pa_ya.middleware`                                                      | Calidad        |
| RNF-01 | Tiempo de inicio inferior a 3 segundos.                                                            | Rendimiento    |
| RNF-02 | Latencia añadida por validación JWT < 50 ms (p99).                                                 | Rendimiento    |
| RNF-03 | Soportar al menos 100 peticiones concurrentes sin degradación.                                     | Escalabilidad  |
| RNF-04 | Ninguna configuración sensible hardcodeada; todo desde variables de entorno.                       | Seguridad      |
| RNF-05 | Los logs nunca deben mostrar contraseñas, tokens completos ni secretos.                            | Seguridad      |
| RNF-06 | Código documentado con JavaDoc y principios SOLID.                                                 | Mantenibilidad |
| RNF-07 | Cobertura de pruebas unitarias ≥ 90% en lógica de negocio (filtro, auth, Jasypt).                  | Calidad        |
| RNF-08 | Portable en cualquier SO con Java 21 y acceso a PostgreSQL.                                        | Portabilidad   |
| RNF-09 | Secreto JWT y expiración fácilmente rotables sin cambios de código.                                | Operabilidad   |
| RNF-10 | Uso de SLF4J con niveles INFO, WARN, ERROR.                                                        | Estándares     |
| RNF-11 | Generacion de token < 100 ms                                                                       | Rendimiento    |
| RNF-12 | Usar HttpOnly y Secure en cookies.                                                                 | Seguridad      |
| RNF-13 | Implementar anti-CSRF tokens en solicitudes mutables.                                              | Seguridad      |
| RNF-14 | Registrar intentos fallidos de refresco de token (ej: Failed refresh token attempt for user: {id}) | Estándares     |
| RNF-15 | Usar Redis como caché para refreshToken (clave: refresh_tokens:{userId}).                          | Rendimiento    |
| RNF-16 | Implementar caching de usuarios en Redis para evitar consultas a BD.                               | Rendimiento    |
| RNF-17 | Usar Redis Cluster para alta disponibilidad.                                                       | Rendimiento    |
| RNF-18 | Implementar failover para Redis en caso de caída.                                                  | Calidad        |
| RNF-19 | Cumplir con OWASP Token Management.                                                                | Estándares     |
| RNF-20 | Evitar almacenamiento de tokens en BD (usar Redis).                                                | Seguridad      |
| RNF-21 | Usar OAuth2 como referencia (aunque no se implemente).                                             | Calidad        |
| RNF-22 | Seguir RFC 6750 para uso de Bearer Tokens.                                                         | Calidad        |

---
## Posibles flujos

### Flujo general de interceptación y validación de token
```mermaid
graph LR
    A[Solicitud entrante] --> B{¿Path exento?\n /api/v1/mdl/auth/**\n o /actuator/**?}
    B -- Sí --> C[Pasar al backend]
    B -- No --> D[Extraer token JWT\n del header Authorization]
    D --> E{¿Token presente?\n y formato correcto?}
    E -- No --> F[401 Unauthorized\n + JSON error]
    E -- Sí --> G[Validar firma, expiración,\n estructura y roles]
    G --> H{¿Token válido?}
    H -- Sí --> I[Redirigir 302 a\n TARGET_URL + path + query + body]
    H -- No --> F
```
### Flujo de login y generación de tokens
```mermaid
graph LR
A[POST /api/v1/mdl/auth/login] --> B[Credenciales\n user/pass]
B --> C[Consultar tabla 'users'\n en PostgreSQL]
C --> D{¿Usuario existe?}
D -- No --> E[401 Unauthorized]
D -- Sí --> F[Verificar contraseña\n con BCrypt]
F --> G{¿Match?}
G -- No --> E
G -- Sí --> H[Generar access token\n JWT con RS256]
H --> I[Generar refresh token\n JWT con RS256]
I --> J[Almacenar refreshToken\n en Redis con TTL\n 7 días]
J --> K[Devolver:\n - accessToken en header\n - refreshToken en cookie\n HttpOnly, SameSite=Strict]
```

### Flujo de refresh token
```mermaid
graph LR
    A[POST /api/v1/mdl/auth/refresh] --> B[Extraer refreshToken\n de la cookie]
    B --> C{Validar origen\n Origin header}
    C -- No coincide --> D[403 / Rechazar]
    C -- Válido --> E[Verificar firma, expiración\n y que no esté revocado]
    E --> F{¿Refresh token válido?}
    F -- No --> G[401 Unauthorized]
    F -- Sí --> H[Invalidar refreshToken actual\n marcar como revocado en Redis]
    H --> I[Generar nuevos accessToken\n y refreshToken]
    I --> J[Almacenar nuevo refreshToken\n en Redis]
    J --> K[Devolver ambos tokens:\n accessToken en header,\n refreshToken en cookie]
```

### Flujo de revocación
```mermaid
graph LR
    A[POST /api/v1/mdl/auth/revoke] --> B[Extraer refreshToken\n de la cookie]
    B --> C[Verificar existencia\n en Redis]
    C --> D{¿Token presente?}
    D -- No --> E[400 / No válido]
    D -- Sí --> F[Marcar token como revocado\n clave: revoked_refresh_tokens:token]
    F --> G[Eliminar entrada original\n de refreshToken en Redis]
    G --> H[Limpiar cookie\n setear expirada]
    H --> I[200 OK\n Logout exitoso]
```

### Mecanismo de bloqueo por intentos fallidos
```mermaid
graph LR
    A[Respuesta 401 Unauthorized] --> B[Incrementar contador\n de fallos para la IP]
    B --> C{Contador >= 3?}
    C -- No --> D[Registrar intento\n y continuar]
    C -- Sí --> E[Bloquear IP durante\n JWT_TIME_EXCEPTION_BAN ms]
    E --> F[Rechazar todas las peticiones\n de esa IP hasta desbloqueo]
    F --> G[Al expirar el tiempo,\n reiniciar contador]
```

---

## Stack Tecnológico
- **Java** 21
- **Spring Boot** 3.x (web, data-jpa, actuator)
- **Maven** 3.8+
- **Redis**: Se puede crear con el siguiente comando (**docker run -d --name redis -p 6379:6379  redis:latest**)
- **JWT**: io.jsonwebtoken (jjwt-api, impl, jackson)
- **Base de datos**: SQL Server: yo la cree en docker con este comando (**docker run -e "ACCEPT_EULA=Y" -e "MSSQL_SA_PASSWORD=Paswd123" -p 1433:1433 --name sql_server_docker -d mcr.microsoft.com/mssql/server:2022-latest**)
- **Pool de conexiones**: HikariCP (configuración programática)
- **Cifrado**: Jasypt Spring Boot Starter
- **Métricas**: Micrometer + Prometheus
- **Pruebas**: JUnit 5, Mockito, Spring Boot Test

---

## Variables de Entorno y Configuración

### Archivo `application.yml`
```yaml
server:
  port: ${SERVER_PORT:8080}

spring:
  sql:
    init:
      mode: always
  jpa:
    hibernate:
      ddl-auto: validate

management:
  endpoints:
    web:
      exposure:
        include: health,info,prometheus
  metrics:
    export:
      prometheus:
        enabled: true

jwt:
  expiration-ms: ${JWT_EXPIRATION_MS:3600000}
```