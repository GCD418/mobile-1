# Tarea: Crear Backend en Spring Boot para Autenticación Biométrica y Rotación de Refresh Tokens

## 1. Contexto y Objetivo
Estamos construyendo el backend oficial para una aplicación móvil KMP que utiliza biometría (facial/huella) y un flujo estricto de dos instancias:
1. **Instancia 1 (Primer Desbloqueo):** Canjea un `enrollmentToken` temporal por el primer par de tokens (`access_token` + `refresh_token`).
2. **Instancia 2+ (Desbloqueos Siguientes):** Aplica *Refresh Token Rotation* recibiendo el `refreshToken` anterior, invalidándolo y emitiendo uno nuevo.

**Requisitos técnicos:**
- **Stack:** Spring Boot 4.x (Java 21), Spring Security, Spring Data JPA, PostgreSQL,jjwt (io.jsonwebtoken) conectado a una BD en Neon (facilita la configuración para incluir los datos requeridos para la conexión)
- **Arquitectura:** Clean Architecture (Capas: `domain`, `application`/`usecase`, `infrastructure/persistence`, `presentation/controller`).
- **NO escribas tests.** El objetivo es levantar un proyecto 100% funcional listo para ejecutarse (`./gradlew bootRun`).

---

## 2. Estructura de Base de Datos (JPA Entities)

Crea las siguientes entidades con PostgreSQL:

### A. Entidad `UserEntity` (`users`)
- `id` (Long, Primary Key, Auto-increment)
- `email` (String, Unique, Not Null)
- `passwordHash` (String, Not Null - cifrado con BCrypt)
- `createdAt` (LocalDateTime)

### B. Entidad `UserSessionEntity` (`user_sessions`)
- `id` (Long, Primary Key, Auto-increment)
- `userId` (Long, Foreign Key hacia `users`)
- `deviceId` (String, Not Null - identificador único del teléfono móvil)
- `enrollmentToken` (String, Nullable - Token temporal de un solo uso para la Instancia 1)
- `refreshTokenHash` (String, Nullable - Hash SHA-256 del último refresh token emitido para la Instancia 2+)
- `refreshTokenExpiresAt` (LocalDateTime, Nullable)
- `isRevoked` (Boolean, default false)
- `updatedAt` (LocalDateTime)

---

## 3. Implementación por Capas (Clean Architecture)

### A. Capa `domain`
- Excepciones de dominio: `InvalidEnrollmentTokenException`, `InvalidRefreshTokenException`, `UnauthorizedException`.
- Modelos de dominio limpios desacoplados de JPA.

### B. Capa `application` (Casos de Uso / Servicios)
1. **`LoginUseCase`:**
   - Recibe `email` y `password`. Valida credenciales.
   - Si son válidas, genera un `enrollmentToken` seguro (UUID aleatorio o JWT de corta duración, ej. 5 minutos), lo guarda en la tabla `user_sessions` asociado al `deviceId` enviado en el header/body, y lo retorna.
2. **`InitialBiometricTokenUseCase`:**
   - Recibe `enrollmentToken` y `deviceId`.
   - Busca la sesión activa que coincida con ambos. Si no existe o ya expiró/fue usada, lanza `InvalidEnrollmentTokenException`.
   - **Operación Atómica (@Transactional):** Quema el `enrollmentToken` (lo fija a `null`), genera un nuevo `accessToken` (JWT de 15 min) y un nuevo `refreshToken` (JWT de 30 días o UUID aleatorio), guarda el hash del `refreshToken` en base de datos, y retorna el par de tokens.
3. **`RefreshBiometricTokenUseCase`:**
   - Recibe el `refreshToken` actual y el `deviceId`.
   - Verifica la sesión por `deviceId`. Compara el hash del `refreshToken` recibido con el almacenado.
   - Si no coincide o la sesión está revocada, **aplica seguridad defensiva (Robo de Sesión):** revoca toda la sesión de ese dispositivo y lanza `InvalidRefreshTokenException`.
   - **Operación Atómica (@Transactional):** Rota el `refreshToken`, genera un nuevo `accessToken`, actualiza la base de datos y retorna el nuevo par de tokens.

### C. Capa `presentation` (Controllers REST)
Crea los endpoints bajo el prefijo `/api/v1/auth`:

1. **`POST /api/v1/auth/login`**
   - Request Body: `{ "email": "...", "password": "...", "deviceId": "..." }`
   - Response: `{ "enrollmentToken": "..." }`
2. **`POST /api/v1/auth/biometric/initial-token`**
   - Request Body: `{ "enrollmentToken": "...", "deviceId": "..." }`
   - Response: `{ "accessToken": "...", "refreshToken": "..." }`
3. **`POST /api/v1/auth/biometric/refresh`**
   - Request Body: `{ "refreshToken": "...", "deviceId": "..." }`
   - Response: `{ "accessToken": "...", "refreshToken": "..." }`

---

## 4. Configuración y Seguridad
- Configura `SecurityFilterChain` en Spring Security para permitir acceso público (`permitAll`) exclusivamente a los endpoints de autenticación (`/api/v1/auth/**`), exigiendo autenticación Bearer para cualquier otro endpoint futuro.
- Configura `application.yml` con conexión a PostgreSQL (`jdbc:postgresql://localhost:5432/biometric_db`) y credenciales por defecto de desarrollo.
- Crea un `DataInitializer` (CommandLineRunner) que inserte automáticamente un usuario de prueba en la base de datos al arrancar la app (`email: test@example.com`, `password: password123`), facilitando las pruebas inmediatas desde la app móvil.

## 5. Verificación Final
Asegúrate de que el proyecto compile sin errores y esté listo para ejecutarse con `./gradlew bootRun`.

Todas las herramientas que requieras están dentro de un contenedor distrobox al que puedes acceder con el comando: "distrobox enter devbox". En este entorno no está instalado nada
