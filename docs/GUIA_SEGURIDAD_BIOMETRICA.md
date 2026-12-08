# Guía Completa de Implementación: Seguridad Biométrica y Máquina de Estados de Sesión (KMP + Android + Clean Architecture)

Esta guía documenta paso a paso cómo implementar autenticación biométrica de nivel productivo (huella digital, reconocimiento facial 3D y **reconocimiento facial 2D `BIOMETRIC_WEAK`** en Android) sobre **Kotlin Multiplatform (KMP)** siguiendo **Clean Architecture** (`domain`, `data`, `presentation`, `di`).

---

## 1. Conceptos Fundamentales: Tokens, Seguridad y Máquina de Estados

### 1.1 ¿Qué es y para qué sirve cada token?

| Elemento | ¿Qué es? | ¿Dónde se guarda? | Propósito y reglas de seguridad |
| :--- | :--- | :--- | :--- |
| **`deviceId`** | Identificador único generado por la app para el dispositivo físico (ej. `DEV_a1b2c3d4e5f6`). | **Cifrado en disco** (`KSafe`). | Vincula el `enrollmentToken` y el `refreshToken` a un único dispositivo. El backend debe rechazar tokens presentados con un `deviceId` distinto al que los originó. |
| **`enrollmentToken`** | Token temporal **de un solo uso** emitido por el backend tras el login tradicional (email + contraseña). | **Cifrado en disco** (`KSafe`). Se borra inmediatamente después del primer desbloqueo exitoso. | Permite completar la **Instancia 1** (primer desbloqueo biométrico). Evita guardar credenciales o emitir un `refreshToken` sin haber verificado primero el sensor biométrico del dispositivo. |
| **`accessToken`** | Token JWT de corta duración (ej. 5–15 min) enviado en el header `Authorization: Bearer <accessToken>` para consumir endpoints de negocio. | **Exclusivamente en memoria RAM** (dentro de `SessionState.Unlocked`). **Nunca** se persiste en disco. | Autoriza peticiones protegidas. Al cerrar la app, bloquear sesión manualmente o enviarla a segundo plano (`ON_STOP`), se purga inmediatamente de la RAM. |
| **`refreshToken`** | Token de larga duración (ej. 7–30 días) usado para solicitar un nuevo par de tokens **solo después** de superar el prompt biométrico. | **Cifrado en disco** (`KSafe`). | Permite la **Instancia 2+** (siguientes desbloqueos). **Debe rotarse en cada uso**: el backend invalida el `refreshToken` anterior y emite uno nuevo. Si alguien intenta reutilizar uno anterior, el backend debe revocar la sesión (`401`/`403`). |

> **Regla crítica de arquitectura (Sin Auto-Refresh silencioso):**
> No se debe usar `refreshTokens { ... }` del plugin `Auth` de Ktor. Si un endpoint protegido responde `401 Unauthorized`, la app **no** refresca el token automáticamente en segundo plano; en su lugar, invoca `lockSession()`, purga el `accessToken` de la RAM y obliga al usuario a autenticarse nuevamente con biometría para ejecutar el refresh dentro de `unlockAndAuthenticate()`.

---

### 1.2 Máquina de Estados de Sesión (`SessionState`)

La aplicación modela toda la sesión en tres estados excluyentes:

1. **`Unregistered` (No enrolado):**
   - **Disco (`KSafe`):** `enrollmentToken == null`, `refreshToken == null`.
   - **RAM:** `accessToken == null`.
   - **Acción del usuario:** Iniciar sesión (email/password) para obtener un `enrollmentToken`.
2. **`Locked(isFirstUnlockPending: Boolean)` (Sesión bloqueada):**
   - **RAM:** `accessToken == null` (purgado).
   - **Subestado Instancia 1 (`isFirstUnlockPending == true`):** Existe `enrollmentToken` en `KSafe` y `refreshToken == null`. El próximo desbloqueo biométrico exitoso llamará a `POST /api/v1/auth/biometric/initial-token`.
   - **Subestado Instancia 2+ (`isFirstUnlockPending == false`):** `enrollmentToken == null` y existe `refreshToken` en `KSafe`. El próximo desbloqueo biométrico exitoso llamará a `POST /api/v1/auth/biometric/refresh`.
3. **`Unlocked(accessToken, authStageDescription, refreshCount)` (Sesión activa):**
   - **Disco (`KSafe`):** `enrollmentToken == null`, `refreshToken != null` (cifrado).
   - **RAM:** `accessToken != null` disponible para adjuntar en `Authorization: Bearer <accessToken>`.
   - **Transiciones de salida:**
     - App pasa a segundo plano (`ON_STOP`), botón manual de bloqueo o `401` en endpoint de negocio → **`Locked(isFirstUnlockPending = false)`** (se descarta `accessToken` de RAM).
     - Usuario presiona *"Resetear enrolamiento"* → **`Unregistered`** (se borran todos los tokens de `KSafe`).

```mermaid
stateDiagram-v2
    [*] --> Unregistered: Inicio sin tokens en KSafe
    [*] --> Locked_1: Inicio con enrollmentToken en KSafe
    [*] --> Locked_2: Inicio con refreshToken en KSafe

    Unregistered --> Locked_1: POST /api/v1/auth/login\n(Guarda enrollmentToken cifrado)

    state "Locked (Instancia 1)\nisFirstUnlockPending = true" as Locked_1
    state "Locked (Instancia 2+)\nisFirstUnlockPending = false" as Locked_2

    Locked_1 --> Unlocked: Biometría OK +\nPOST /api/v1/auth/biometric/initial-token\n(Borra enrollmentToken, guarda refreshToken)
    Locked_1 --> Unregistered: HTTP 401/403 (expirado/revocado)\no resetEnrollment()

    Unlocked --> Locked_2: ON_STOP (Background Lock),\nlockSession() o 401 en API protegida\n(Purga accessToken de RAM)
    Unlocked --> Unregistered: resetEnrollment()

    Locked_2 --> Unlocked: Biometría OK +\nPOST /api/v1/auth/biometric/refresh\n(Rota refreshToken en KSafe)
    Locked_2 --> Unregistered: HTTP 401/403 (revocado/expirado)\no resetEnrollment()
```

---

### 1.3 Contrato Backend (Qué debe entregar el servidor en cada caso)

Todo backend (Spring Boot, Node.js, Go, .NET, etc.) que quiera integrarse con esta implementación debe exponer estos endpoints bajo JSON (`Content-Type: application/json`):

#### 1) Login / Enrolamiento Inicial — `POST /api/v1/auth/login` (Público)
- **Request:**
  ```json
  {
    "email": "test@example.com",
    "password": "password123",
    "deviceId": "DEV_a1b2c3d4e5f6"
  }
  ```
  *(Opcionalmente puede enviarse el header `X-Device-Id: DEV_a1b2c3d4e5f6`)*
- **Respuesta `200 OK`:**
  ```json
  {
    "enrollmentToken": "eyJhbGciOi..."
  }
  ```
- **Errores esperados:**
  - `401 Unauthorized`: Credenciales inválidas. La app permanece en `Unregistered` y muestra error.
- **Responsabilidad del backend:** Crear/actualizar la sesión asociada al `deviceId`, almacenar el `enrollmentToken` de un solo uso y limpiar cualquier `refreshToken` previo de ese dispositivo.

#### 2) Instancia 1: Canje de Token Inicial — `POST /api/v1/auth/biometric/initial-token` (Público)
- **Request:**
  ```json
  {
    "enrollmentToken": "eyJhbGciOi...",
    "deviceId": "DEV_a1b2c3d4e5f6"
  }
  ```
- **Respuesta `200 OK`:**
  ```json
  {
    "accessToken": "eyJhbGciOi...",
    "refreshToken": "rt_v1_..."
  }
  ```
- **Errores esperados:**
  - `401 Unauthorized` o `403 Forbidden`: El `enrollmentToken` ya fue usado, expiró o no corresponde al `deviceId`. **Efecto en la app:** ejecuta `resetEnrollment()`, borra `KSafe` y vuelve a `Unregistered` mostrando *"Sesión revocada o expirada, inicia sesión nuevamente"*.
- **Responsabilidad del backend:** Verificar `enrollmentToken` + `deviceId`, **invalidar el `enrollmentToken` inmediatamente** (un solo uso), guardar el hash del nuevo `refreshToken` y devolver el par inicial.

#### 3) Instancia 2+: Rotación de Refresh Token — `POST /api/v1/auth/biometric/refresh` (Público)
- **Request:**
  ```json
  {
    "refreshToken": "rt_v1_...",
    "deviceId": "DEV_a1b2c3d4e5f6"
  }
  ```
- **Respuesta `200 OK`:**
  ```json
  {
    "accessToken": "eyJhbGciOi...",
    "refreshToken": "rt_v2_..."
  }
  ```
- **Errores esperados:**
  - `401 Unauthorized` o `403 Forbidden`: `refreshToken` expirado, revocado, reutilizado o de otro `deviceId`. **Efecto en la app:** ejecuta `resetEnrollment()`, limpia `KSafe` y vuelve a `Unregistered`.
- **Responsabilidad del backend:** Validar el hash del `refreshToken` + `deviceId`, revocar/reemplazar el anterior con el nuevo (rotación) y emitir un nuevo `accessToken` + `refreshToken`.

#### 4) Endpoints de Negocio Protegidos — ej. `GET /api/protected-resource` (Protegido con JWT)
- **Header enviado automáticamente por la app:**
  ```http
  Authorization: Bearer <accessToken>
  ```
- **Respuesta `200 OK`:** Recurso de negocio en JSON/texto.
- **Respuesta `401 Unauthorized`:** El `accessToken` expiró o es inválido. **Efecto en la app:** el `HttpResponseValidator` llama automáticamente a `lockSession()`, purga el `accessToken` de la RAM y exige un nuevo desbloqueo biométrico + refresh.

---

### 1.4 Escenarios de Expiración: ¿Qué pasa cuando vencen los tokens?

#### Caso A: El usuario pasa mucho tiempo sin abrir la app y el `refreshToken` expira
1. Mientras la app no se usa, el `refreshToken` vencido permanece cifrado en `KSafe` y la app arranca en `Locked(isFirstUnlockPending = false)`.
2. Cuando el usuario intenta desbloquear con biometría, supera el prompt biométrico y la app envía `POST /api/v1/auth/biometric/refresh` con ese `refreshToken` + `deviceId`.
3. El backend detecta que el `refreshToken` expiró (o fue revocado) y responde **`401 Unauthorized`** o **`403 Forbidden`**.
4. `BiometricSessionRepositoryImpl` captura `UnauthorizedException` y llama automáticamente a **`resetEnrollment()`**:
   - Borra `enrollmentToken` y `refreshToken` de `KSafe` y reinicia `refreshCount` a `0`.
   - Emite `SessionState.Unregistered` y muestra *"Sesión revocada o expirada, inicia sesión nuevamente"*.
5. El usuario debe volver a autenticarse con sus credenciales (login tradicional) para recibir un nuevo `enrollmentToken`.

#### Caso B: Durante una sesión activa (`Unlocked`) el `accessToken` expira
1. Como **no** existe auto-refresh silencioso en segundo plano, la siguiente petición a un endpoint de negocio envía el `accessToken` vencido en `Authorization: Bearer ...`.
2. El backend valida el JWT, detecta que expiró y responde **`401 Unauthorized`**.
3. El `HttpResponseValidator` de `BiometricHttpClientFactory` detecta que el `401` ocurrió en un endpoint de negocio (no en `/auth/login` ni `/auth/biometric/*`) e invoca **`lockSession()`** de inmediato:
   - Purga el `accessToken` vencido de la memoria RAM.
   - Mantiene el `refreshToken` cifrado en `KSafe`.
   - Cambia el estado a **`SessionState.Locked(isFirstUnlockPending = false)`** (Instancia 2+).
4. La UI muestra la pantalla de bloqueo y solicita al usuario desbloquear con biometría. Al confirmar huella/rostro, se ejecuta `POST /api/v1/auth/biometric/refresh`, se rota el `refreshToken` y se carga un nuevo `accessToken` fresco en RAM para continuar la sesión.

---

## 2. Dependencias y Versiones Actuales

### 2.1 Tabla de librerías y qué hace cada una

| Librería / Artefacto | Versión probada | Source Set / Módulo | ¿Qué hace? |
| :--- | :--- | :--- | :--- |
| `eu.anifantakis:ksafe` | `3.3.0` | `shared/commonMain` | Almacenamiento clave-valor cifrado multiplataforma (Android Keystore + DataStore / iOS Keychain). Persiste `enrollmentToken`, `refreshToken`, `refreshCount` y `deviceId` cifrados en disco. |
| `androidx.biometric:biometric` | `1.1.0` | `shared/androidMain` | API oficial de Jetpack para mostrar el diálogo biométrico nativo (`BiometricPrompt`) y consultar capacidades del hardware (`BiometricManager`), permitiendo habilitar `BIOMETRIC_STRONG` y `BIOMETRIC_WEAK` (rostro 2D). |
| `androidx.appcompat:appcompat` | `1.7.1` | `androidApp` | Provee `AppCompatActivity` (subclase de `FragmentActivity`) y los temas `Theme.AppCompat.*`, requisito obligatorio de `BiometricPrompt` en tiempo de ejecución. |
| `io.ktor:ktor-client-core` | `3.4.1` | `shared/commonMain` | Motor base del cliente HTTP multiplataforma, incluyendo interceptores (`createClientPlugin`), `DefaultRequest` y `HttpResponseValidator`. |
| `io.ktor:ktor-client-okhttp` | `3.4.1` | `shared/androidMain` | Engine HTTP nativo basado en OkHttp para Android. |
| `io.ktor:ktor-client-darwin` | `3.4.1` | `shared/iosMain` | Engine HTTP nativo basado en `NSURLSession` para iOS. |
| `io.ktor:ktor-client-content-negotiation` | `3.4.1` | `shared/commonMain` | Plugin de Ktor para serializar/deserializar automáticamente cuerpos JSON en requests y responses. |
| `io.ktor:ktor-serialization-kotlinx-json` | `3.4.1` | `shared/commonMain` | Conector entre `ContentNegotiation` de Ktor y `kotlinx.serialization`. |
| `org.jetbrains.kotlinx:kotlinx-serialization-json` | `1.8.0` | `shared/commonMain` | Serialización/deserialización de DTOs `@Serializable` en Kotlin Multiplatform sin reflexión. |
| `org.jetbrains.androidx.lifecycle:lifecycle-runtime-compose` | `2.11.0-beta01` | `shared/commonMain` | Expone `LocalLifecycleOwner` y `LifecycleEventObserver` en Compose Multiplatform para detectar `ON_STOP` (Background Lock). |
| `org.jetbrains.androidx.lifecycle:lifecycle-viewmodel-compose` | `2.11.0-beta01` | `shared/commonMain` | Provee `ViewModel` y `viewModelScope` compartidos entre plataformas. |
| `io.insert-koin:koin-core` / `koin-compose` / `koin-compose-viewmodel` | `4.2.2` | `shared/commonMain` | Inyección de dependencias multiplataforma para registrar `KSafe`, `BiometricPromptAuthenticator`, `HttpClient`, DataSources, Repositorio, UseCases y ViewModel. |

**Toolchain base utilizada:** Kotlin `2.4.10`, AGP `9.0.1`, Compose Multiplatform `1.11.1`, `android-minSdk = 24`, `android-compileSdk = 36`.

### 2.2 Configuración en `gradle/libs.versions.toml`

```toml
[versions]
agp = "9.0.1"
android-compileSdk = "36"
android-minSdk = "24"
android-targetSdk = "36"
androidx-activity = "1.13.0"
androidx-appcompat = "1.7.1"
androidx-biometric = "1.1.0"
androidx-lifecycle = "2.11.0-beta01"
composeMultiplatform = "1.11.1"
kotlin = "2.4.10"
koinBom = "4.2.2"
kotlinxSerializationJson = "1.8.0"
ktor = "3.4.1"
ksafe = "3.3.0"

[libraries]
androidx-appcompat = { module = "androidx.appcompat:appcompat", version.ref = "androidx-appcompat" }
androidx-activity-compose = { module = "androidx.activity:activity-compose", version.ref = "androidx-activity" }
androidx-biometric = { module = "androidx.biometric:biometric", version.ref = "androidx-biometric" }
androidx-lifecycle-viewmodelCompose = { module = "org.jetbrains.androidx.lifecycle:lifecycle-viewmodel-compose", version.ref = "androidx-lifecycle" }
androidx-lifecycle-runtimeCompose = { module = "org.jetbrains.androidx.lifecycle:lifecycle-runtime-compose", version.ref = "androidx-lifecycle" }
ksafe = { module = "eu.anifantakis:ksafe", version.ref = "ksafe" }
koin-core = { module = "io.insert-koin:koin-core", version.ref = "koinBom" }
koin-compose = { module = "io.insert-koin:koin-compose", version.ref = "koinBom" }
koin-compose-viewmodel = { module = "io.insert-koin:koin-compose-viewmodel", version.ref = "koinBom" }
kotlinx-serialization-json = { module = "org.jetbrains.kotlinx:kotlinx-serialization-json", version.ref = "kotlinxSerializationJson" }
ktor-client-core = { module = "io.ktor:ktor-client-core", version.ref = "ktor" }
ktor-client-okhttp = { module = "io.ktor:ktor-client-okhttp", version.ref = "ktor" }
ktor-client-darwin = { module = "io.ktor:ktor-client-darwin", version.ref = "ktor" }
ktor-client-content-negotiation = { module = "io.ktor:ktor-client-content-negotiation", version.ref = "ktor" }
ktor-serialization-kotlinx-json = { module = "io.ktor:ktor-serialization-kotlinx-json", version.ref = "ktor" }
```

### 2.3 Configuración en `shared/build.gradle.kts` y `androidApp/build.gradle.kts`

En `shared/build.gradle.kts` (asegúrate de tener el plugin `kotlinSerialization` habilitado):

```kotlin
sourceSets {
    commonMain.dependencies {
        implementation(libs.androidx.lifecycle.viewmodelCompose)
        implementation(libs.androidx.lifecycle.runtimeCompose)
        implementation(libs.koin.core)
        implementation(libs.koin.compose)
        implementation(libs.koin.compose.viewmodel)
        implementation(libs.kotlinx.serialization.json)
        implementation(libs.ktor.client.core)
        implementation(libs.ktor.client.content.negotiation)
        implementation(libs.ktor.serialization.kotlinx.json)
        implementation(libs.ksafe)
    }
    androidMain.dependencies {
        implementation(libs.ktor.client.okhttp)
        implementation(libs.androidx.biometric)
    }
    iosMain.dependencies {
        implementation(libs.ktor.client.darwin)
    }
}
```

En `androidApp/build.gradle.kts`:

```kotlin
dependencies {
    implementation(project(":shared"))
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.activity.compose)
}
```

---

## 3. Configuración Obligatoria en Android

### 3.1 `MainActivity.kt` debe extender de `AppCompatActivity`

`androidx.biometric.BiometricPrompt` exige una instancia de `FragmentActivity` (o su subclase `AppCompatActivity`). Si solo extiendes de `ComponentActivity`, fallará en tiempo de ejecución.

```kotlin
class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            App()
        }
    }
}
```

### 3.2 Permisos obligatorios y tema compatible con AppCompat en `AndroidManifest.xml`

- **Permiso `INTERNET` (obligatorio):** Toda app Android que realice llamadas HTTP con Ktor/OkHttp debe declarar `<uses-permission android:name="android.permission.INTERNET" />` en `AndroidManifest.xml` (sin él, cualquier petición falla con `SecurityException`). Al ser un permiso de nivel *normal*, Android lo concede automáticamente al instalar la app y **no** requiere solicitarlo con un diálogo en tiempo de ejecución. *(El permiso `USE_BIOMETRIC` ya lo fusiona automáticamente la librería `androidx.biometric`).*
- **Tema AppCompat (obligatorio):** `AppCompatActivity` lanza `IllegalStateException` al iniciar si el tema del manifest no hereda de `Theme.AppCompat`.

```xml
<manifest xmlns:android="http://schemas.android.com/apk/res/android">
    <!-- Obligatorio para Ktor/OkHttp (permiso normal: no requiere diálogo en runtime) -->
    <uses-permission android:name="android.permission.INTERNET" />
    <!-- Opcional: útil si deseas verificar conectividad antes de lanzar peticiones -->
    <uses-permission android:name="android.permission.ACCESS_NETWORK_STATE" />

    <application
        android:name=".MainApplication"
        android:theme="@style/Theme.AppCompat.Light.NoActionBar">
        <activity
            android:name=".MainActivity"
            android:exported="true">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>
    </application>
</manifest>
```

### 3.3 Registro del rastreador de Activity en `MainApplication.kt`

```kotlin
class MainApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        CurrentActivityHolder.register(this)
        initKoinAndroid(this)
    }
}
```

---

## 4. Estructura Clean Architecture

```text
biometrics/
├── domain/
│   ├── model/
│   │   ├── SessionState.kt
│   │   ├── TokenPair.kt
│   │   ├── BiometricAuthOutcome.kt
│   │   ├── BiometricAuthException.kt
│   │   └── UnauthorizedException.kt
│   ├── repository/
│   │   └── BiometricSessionRepository.kt
│   └── usecase/
│       ├── ObserveSessionStateUseCase.kt
│       ├── EnrollBiometricsUseCase.kt
│       ├── UnlockWithBiometricsUseCase.kt
│       ├── LockSessionUseCase.kt
│       ├── ResetEnrollmentUseCase.kt
│       ├── SimulateProtectedApiRequestUseCase.kt
│       └── OpenSecuritySettingsUseCase.kt
├── data/
│   ├── dto/BiometricAuthDtos.kt
│   ├── network/BiometricHttpClientFactory.kt
│   ├── security/
│   │   ├── BiometricPromptAuthenticator.kt          (commonMain - expect)
│   │   ├── BiometricPromptAuthenticator.android.kt  (androidMain - actual)
│   │   ├── CurrentActivityHolder.kt                 (androidMain)
│   │   └── BiometricPromptAuthenticator.ios.kt      (iosMain - actual stub)
│   ├── datasource/
│   │   ├── BiometricRemoteDataSource.kt
│   │   ├── KtorBiometricRemoteDataSource.kt
│   │   └── FakeBiometricRemoteDataSource.kt
│   └── repository/
│       └── BiometricSessionRepositoryImpl.kt
└── presentation/
    ├── lifecycle/SessionLifecycleObserver.kt
    ├── viewmodel/
    │   ├── BiometricSessionState.kt
    │   ├── BiometricSessionEvent.kt
    │   └── BiometricSessionViewModel.kt
    └── screen/BiometricSessionScreen.kt
```

---

## 5. Paso 1: Capa `domain` (`commonMain`)

### 5.1 Modelos y Excepciones

```kotlin
// domain/model/SessionState.kt
sealed interface SessionState {
    data object Unregistered : SessionState

    data class Locked(
        val isFirstUnlockPending: Boolean,
    ) : SessionState

    data class Unlocked(
        val accessToken: String,
        val authStageDescription: String,
        val refreshCount: Int,
    ) : SessionState
}

// domain/model/TokenPair.kt
data class TokenPair(
    val accessToken: String,
    val refreshToken: String,
)

// domain/model/BiometricAuthOutcome.kt
sealed interface BiometricAuthOutcome {
    data object Success : BiometricAuthOutcome
    data object Cancelled : BiometricAuthOutcome
    data object NoBiometricsEnrolled : BiometricAuthOutcome
    data object Lockout : BiometricAuthOutcome
    data object HardwareUnavailable : BiometricAuthOutcome
    data class Error(val message: String) : BiometricAuthOutcome
}

// domain/model/BiometricAuthException.kt
class BiometricAuthException(
    val outcome: BiometricAuthOutcome,
    override val message: String = outcome.toReadableMessage(),
) : Exception(message)

fun BiometricAuthOutcome.toReadableMessage(): String = when (this) {
    BiometricAuthOutcome.Success -> "Autenticación biométrica exitosa."
    BiometricAuthOutcome.Cancelled -> "Autenticación biométrica cancelada por el usuario."
    BiometricAuthOutcome.NoBiometricsEnrolled ->
        "No hay datos biométricos registrados en el dispositivo. Configura tu rostro o huella en Ajustes."
    BiometricAuthOutcome.Lockout ->
        "Sensor biométrico bloqueado temporalmente por demasiados intentos fallidos. Intenta de nuevo en unos segundos."
    BiometricAuthOutcome.HardwareUnavailable ->
        "El hardware biométrico no está disponible en este dispositivo."
    is BiometricAuthOutcome.Error -> message.ifBlank { "Error durante la verificación biométrica." }
}

// domain/model/UnauthorizedException.kt
class UnauthorizedException(
    override val message: String = "Sesión revocada o expirada, inicia sesión nuevamente",
    val statusCode: Int = 401,
) : Exception(message)
```

### 5.2 Repositorio y Casos de Uso

```kotlin
// domain/repository/BiometricSessionRepository.kt
interface BiometricSessionRepository {
    val sessionState: StateFlow<SessionState>
    suspend fun enrollBiometrics(): Result<Unit>
    suspend fun unlockAndAuthenticate(): Result<Unit>
    suspend fun simulateProtectedApiRequest(forceUnauthorized: Boolean = false): Result<String>
    fun lockSession()
    fun resetEnrollment()
    fun openSecuritySettings()
}
```

Cada caso de uso encapsula una única acción sobre `BiometricSessionRepository`:

```kotlin
class ObserveSessionStateUseCase(private val repository: BiometricSessionRepository) {
    operator fun invoke(): StateFlow<SessionState> = repository.sessionState
}

class EnrollBiometricsUseCase(private val repository: BiometricSessionRepository) {
    suspend operator fun invoke(): Result<Unit> = repository.enrollBiometrics()
}

class UnlockWithBiometricsUseCase(private val repository: BiometricSessionRepository) {
    suspend operator fun invoke(): Result<Unit> = repository.unlockAndAuthenticate()
}

class LockSessionUseCase(private val repository: BiometricSessionRepository) {
    operator fun invoke() = repository.lockSession()
}

class ResetEnrollmentUseCase(private val repository: BiometricSessionRepository) {
    operator fun invoke() = repository.resetEnrollment()
}

class SimulateProtectedApiRequestUseCase(private val repository: BiometricSessionRepository) {
    suspend operator fun invoke(forceUnauthorized: Boolean = false): Result<String> =
        repository.simulateProtectedApiRequest(forceUnauthorized = forceUnauthorized)
}

class OpenSecuritySettingsUseCase(private val repository: BiometricSessionRepository) {
    operator fun invoke() = repository.openSecuritySettings()
}
```

---

## 6. Paso 2: Autenticador Biométrico (`expect / actual`) con Rostro 2D (`BIOMETRIC_WEAK`)

### 6.1 Declaración compartida (`commonMain`)

```kotlin
// data/security/BiometricPromptAuthenticator.kt
expect class BiometricPromptAuthenticator {
    suspend fun authenticate(title: String, subtitle: String): BiometricAuthOutcome
    fun openSecuritySettings()
}
```

### 6.2 Proveedor seguro de Activity sin memory leaks (`androidMain`)

Usa `WeakReference<FragmentActivity>` dentro de `Application.ActivityLifecycleCallbacks` para nunca retener una Activity destruida en memoria:

```kotlin
// androidMain: data/security/CurrentActivityHolder.kt
object CurrentActivityHolder : Application.ActivityLifecycleCallbacks {
    private var isRegistered = false
    private var activityRef: WeakReference<FragmentActivity>? = null

    fun register(application: Application) {
        if (isRegistered) return
        isRegistered = true
        application.registerActivityLifecycleCallbacks(this)
    }

    fun getCurrentActivity(): FragmentActivity? = activityRef?.get()

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {
        if (activity is FragmentActivity) activityRef = WeakReference(activity)
    }

    override fun onActivityStarted(activity: Activity) {
        if (activity is FragmentActivity) activityRef = WeakReference(activity)
    }

    override fun onActivityResumed(activity: Activity) {
        if (activity is FragmentActivity) activityRef = WeakReference(activity)
    }

    override fun onActivityPaused(activity: Activity) = Unit
    override fun onActivityStopped(activity: Activity) = Unit
    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit

    override fun onActivityDestroyed(activity: Activity) {
        if (activityRef?.get() === activity) {
            activityRef?.clear()
            activityRef = null
        }
    }
}
```

### 6.3 Implementación Android con `BIOMETRIC_STRONG or BIOMETRIC_WEAK` (`androidMain`)

> **Detalle crítico de Android `BiometricPrompt`:**
> - Habilitar `BIOMETRIC_STRONG or BIOMETRIC_WEAK` es lo que permite usar **reconocimiento facial 2D** en la mayoría de los teléfonos Android (no solo huella o Face Unlock 3D).
> - **No** llames a `setNegativeButtonText(...)` cuando `DEVICE_CREDENTIAL` esté incluido en `setAllowedAuthenticators(...)`, porque Android lanza `IllegalArgumentException`. Aquí solo activamos `DEVICE_CREDENTIAL` como fallback si el dispositivo carece de hardware biométrico en API 30+.

```kotlin
// androidMain: data/security/BiometricPromptAuthenticator.android.kt
actual class BiometricPromptAuthenticator(
    private val appContext: Context,
) {
    actual suspend fun authenticate(title: String, subtitle: String): BiometricAuthOutcome =
        withContext(Dispatchers.Main) {
            val activity = CurrentActivityHolder.getCurrentActivity()
                ?: return@withContext BiometricAuthOutcome.Error(
                    "No se encontró una FragmentActivity/AppCompatActivity activa."
                )

            val biometricManager = BiometricManager.from(activity)
            val biometricAuthenticators =
                BiometricManager.Authenticators.BIOMETRIC_STRONG or
                    BiometricManager.Authenticators.BIOMETRIC_WEAK

            val useDeviceCredentialFallback = when (biometricManager.canAuthenticate(biometricAuthenticators)) {
                BiometricManager.BIOMETRIC_SUCCESS -> false
                BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED ->
                    return@withContext BiometricAuthOutcome.NoBiometricsEnrolled
                BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE,
                BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE,
                BiometricManager.BIOMETRIC_ERROR_SECURITY_UPDATE_REQUIRED,
                BiometricManager.BIOMETRIC_ERROR_UNSUPPORTED -> {
                    val canUseCredential = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
                        biometricManager.canAuthenticate(BiometricManager.Authenticators.DEVICE_CREDENTIAL) ==
                        BiometricManager.BIOMETRIC_SUCCESS
                    if (!canUseCredential) return@withContext BiometricAuthOutcome.HardwareUnavailable
                    true
                }
                else -> false
            }

            suspendCancellableCoroutine { continuation ->
                val executor = ContextCompat.getMainExecutor(activity)
                val callback = object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                        if (continuation.isActive) continuation.resume(BiometricAuthOutcome.Success)
                    }

                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                        if (!continuation.isActive) return
                        val outcome = when (errorCode) {
                            BiometricPrompt.ERROR_USER_CANCELED,
                            BiometricPrompt.ERROR_NEGATIVE_BUTTON,
                            BiometricPrompt.ERROR_CANCELED -> BiometricAuthOutcome.Cancelled

                            BiometricPrompt.ERROR_NO_BIOMETRICS,
                            BiometricPrompt.ERROR_NO_DEVICE_CREDENTIAL -> BiometricAuthOutcome.NoBiometricsEnrolled

                            BiometricPrompt.ERROR_LOCKOUT,
                            BiometricPrompt.ERROR_LOCKOUT_PERMANENT -> BiometricAuthOutcome.Lockout

                            BiometricPrompt.ERROR_HW_NOT_PRESENT,
                            BiometricPrompt.ERROR_HW_UNAVAILABLE -> BiometricAuthOutcome.HardwareUnavailable

                            else -> BiometricAuthOutcome.Error(errString.toString())
                        }
                        continuation.resume(outcome)
                    }
                }

                val biometricPrompt = BiometricPrompt(activity, executor, callback)
                val promptInfoBuilder = BiometricPrompt.PromptInfo.Builder()
                    .setTitle(title)
                    .setSubtitle(subtitle)

                if (useDeviceCredentialFallback) {
                    promptInfoBuilder.setAllowedAuthenticators(
                        biometricAuthenticators or BiometricManager.Authenticators.DEVICE_CREDENTIAL
                    )
                } else {
                    promptInfoBuilder
                        .setAllowedAuthenticators(biometricAuthenticators)
                        .setNegativeButtonText("Cancelar")
                }

                continuation.invokeOnCancellation { biometricPrompt.cancelAuthentication() }

                try {
                    biometricPrompt.authenticate(promptInfoBuilder.build())
                } catch (e: Exception) {
                    if (continuation.isActive) {
                        continuation.resume(BiometricAuthOutcome.Error(e.message ?: "Error al iniciar BiometricPrompt."))
                    }
                }
            }
        }

    actual fun openSecuritySettings() {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Intent(Settings.ACTION_BIOMETRIC_ENROLL).apply {
                putExtra(
                    Settings.EXTRA_BIOMETRIC_AUTHENTICATORS_ALLOWED,
                    BiometricManager.Authenticators.BIOMETRIC_STRONG or
                        BiometricManager.Authenticators.BIOMETRIC_WEAK,
                )
            }
        } else {
            Intent(Settings.ACTION_SECURITY_SETTINGS)
        }

        val context = CurrentActivityHolder.getCurrentActivity() ?: appContext
        runCatching {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }.onFailure {
            val fallback = Intent(Settings.ACTION_SECURITY_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(fallback)
        }
    }
}
```

### 6.4 Stub para iOS (`iosMain`)

```kotlin
// iosMain: data/security/BiometricPromptAuthenticator.ios.kt
actual class BiometricPromptAuthenticator {
    actual suspend fun authenticate(title: String, subtitle: String): BiometricAuthOutcome =
        BiometricAuthOutcome.Success

    actual fun openSecuritySettings() = Unit
}
```

---

## 7. Paso 3: Capa `data` (DTOs, Ktor Client, DataSources y Repositorio con `KSafe`)

### 7.1 DTOs Serializables

```kotlin
// data/dto/BiometricAuthDtos.kt
@Serializable
data class LoginRequest(
    val email: String,
    val password: String,
    val deviceId: String,
)

@Serializable
data class LoginResponse(
    val enrollmentToken: String,
)

@Serializable
data class InitialTokenRequest(
    val enrollmentToken: String,
    val deviceId: String,
)

@Serializable
data class RefreshTokenRequest(
    val refreshToken: String,
    val deviceId: String,
)

@Serializable
data class TokenPairResponse(
    val accessToken: String,
    val refreshToken: String,
)
```

### 7.2 Fábrica de `HttpClient` con Ktor (Sin Auto-Refresh)

Puntos clave de esta configuración:
1. **`expectSuccess = true`:** Fuerza que cualquier código `4xx`/`5xx` dispare `ResponseException` antes de intentar deserializar el cuerpo JSON (evita `NoTransformationFoundException`).
2. **`DefaultRequest` con `ngrok-skip-browser-warning: true`:** Evita que túneles gratuitos de `ngrok-free.dev` devuelvan una página HTML de advertencia (`text/html`) en lugar del JSON de tu backend.
3. **Plugin `BiometricSessionBearerPlugin`:** Lee el `accessToken` de `sessionState` en RAM solo cuando la sesión está `Unlocked` y lo adjunta en `Authorization: Bearer ...` únicamente en endpoints que no sean `/auth/login` ni `/auth/biometric/*`.
4. **`HttpResponseValidator` (`handleResponseExceptionWithRequest`):**
   - `401` en `/auth/login` → error de credenciales.
   - `401` en endpoint de negocio → llama a `lockSession()` y lanza `UnauthorizedException`.
   - `401`/`403` en `/auth/biometric/*` → lanza `UnauthorizedException` para que el repositorio limpie `KSafe` y regrese a `Unregistered`.
   - Cualquier otro `4xx`/`5xx` → lanza una excepción HTTP legible con el código y cuerpo de respuesta.

```kotlin
// data/network/BiometricHttpClientFactory.kt
fun createBiometricHttpClient(
    sessionRepositoryProvider: () -> BiometricSessionRepository,
): HttpClient {
    val bearerInterceptorPlugin = createClientPlugin("BiometricSessionBearerPlugin") {
        onRequest { request, _ ->
            val path = request.url.encodedPath
            val isPublicAuthEndpoint = path.contains("/auth/biometric/") || path.contains("/auth/login")
            if (!isPublicAuthEndpoint) {
                val state = runCatching { sessionRepositoryProvider().sessionState.value }.getOrNull()
                if (state is SessionState.Unlocked && state.accessToken.isNotBlank()) {
                    request.headers.remove(HttpHeaders.Authorization)
                    request.headers.append(HttpHeaders.Authorization, "Bearer ${state.accessToken}")
                }
            }
        }
    }

    return HttpClient {
        expectSuccess = true

        install(DefaultRequest) {
            header("ngrok-skip-browser-warning", "true")
        }

        install(ContentNegotiation) {
            json(
                Json {
                    prettyPrint = true
                    isLenient = true
                    ignoreUnknownKeys = true
                }
            )
        }

        // NO se usa el plugin Auth con refreshTokens { ... }.
        install(bearerInterceptorPlugin)

        HttpResponseValidator {
            handleResponseExceptionWithRequest { cause, request ->
                val responseException = cause as? ResponseException ?: return@handleResponseExceptionWithRequest
                val response = responseException.response
                val status = response.status
                val path = request.url.encodedPath
                val isLoginEndpoint = path.contains("/auth/login")
                val isBiometricAuthEndpoint = path.contains("/auth/biometric/")

                if (status == HttpStatusCode.Unauthorized && isLoginEndpoint) {
                    throw UnauthorizedException(
                        message = "Credenciales inválidas (401 Unauthorized).",
                        statusCode = HttpStatusCode.Unauthorized.value,
                    )
                }

                if (status == HttpStatusCode.Unauthorized && !isBiometricAuthEndpoint) {
                    runCatching { sessionRepositoryProvider().lockSession() }
                    throw UnauthorizedException(
                        message = "401 Unauthorized en endpoint de negocio ($path). Sesión bloqueada automáticamente.",
                        statusCode = HttpStatusCode.Unauthorized.value,
                    )
                }

                if (
                    isBiometricAuthEndpoint &&
                    (status == HttpStatusCode.Unauthorized || status == HttpStatusCode.Forbidden)
                ) {
                    throw UnauthorizedException(
                        message = "Sesión revocada o expirada, inicia sesión nuevamente",
                        statusCode = status.value,
                    )
                }

                val errorBody = runCatching { response.bodyAsText() }.getOrNull().orEmpty().trim()
                val detail = if (errorBody.isNotBlank()) ": $errorBody" else ""
                throw IllegalStateException(
                    "Error HTTP ${status.value} (${status.description}) en $path$detail",
                    responseException,
                )
            }
        }
    }
}
```

### 7.3 Interfaz `BiometricRemoteDataSource` e Implementación Ktor

```kotlin
// data/datasource/BiometricRemoteDataSource.kt
interface BiometricRemoteDataSource {
    suspend fun fetchEnrollmentToken(
        email: String = DEFAULT_EMAIL,
        password: String = DEFAULT_PASSWORD,
        deviceId: String = "",
        deviceName: String = "",
    ): String

    suspend fun requestInitialToken(enrollmentToken: String, deviceId: String = ""): TokenPair
    suspend fun requestRefreshToken(refreshToken: String, deviceId: String = ""): TokenPair
    suspend fun executeProtectedRequest(accessToken: String?, simulateUnauthorized: Boolean = false): String
    fun syncRefreshCount(count: Int) = Unit
    fun resetCounter() = Unit

    companion object {
        const val DEFAULT_EMAIL = "test@example.com"
        const val DEFAULT_PASSWORD = "password123"
    }
}
```

```kotlin
// data/datasource/KtorBiometricRemoteDataSource.kt
class KtorBiometricRemoteDataSource(
    private val httpClient: HttpClient,
    private val baseUrl: String = DEFAULT_BASE_URL,
) : BiometricRemoteDataSource {

    override suspend fun fetchEnrollmentToken(
        email: String,
        password: String,
        deviceId: String,
        deviceName: String,
    ): String {
        val response = httpClient.post("$baseUrl/api/v1/auth/login") {
            contentType(ContentType.Application.Json)
            if (deviceId.isNotBlank()) header("X-Device-Id", deviceId)
            setBody(LoginRequest(email = email, password = password, deviceId = deviceId))
        }
        ensureSuccess(response, "Credenciales inválidas (${response.status.value}).")
        return response.body<LoginResponse>().enrollmentToken
    }

    override suspend fun requestInitialToken(enrollmentToken: String, deviceId: String): TokenPair {
        val response = httpClient.post("$baseUrl/api/v1/auth/biometric/initial-token") {
            contentType(ContentType.Application.Json)
            setBody(InitialTokenRequest(enrollmentToken = enrollmentToken, deviceId = deviceId))
        }
        ensureSuccess(response, "Sesión revocada o expirada, inicia sesión nuevamente")
        val dto = response.body<TokenPairResponse>()
        return TokenPair(accessToken = dto.accessToken, refreshToken = dto.refreshToken)
    }

    override suspend fun requestRefreshToken(refreshToken: String, deviceId: String): TokenPair {
        val response = httpClient.post("$baseUrl/api/v1/auth/biometric/refresh") {
            contentType(ContentType.Application.Json)
            setBody(RefreshTokenRequest(refreshToken = refreshToken, deviceId = deviceId))
        }
        ensureSuccess(response, "Sesión revocada o expirada, inicia sesión nuevamente")
        val dto = response.body<TokenPairResponse>()
        return TokenPair(accessToken = dto.accessToken, refreshToken = dto.refreshToken)
    }

    override suspend fun executeProtectedRequest(
        accessToken: String?,
        simulateUnauthorized: Boolean,
    ): String {
        val response = httpClient.get("$baseUrl/api/protected-resource") {
            if (simulateUnauthorized) {
                header("X-Simulate-401", "true")
            } else if (!accessToken.isNullOrBlank()) {
                header(HttpHeaders.Authorization, "Bearer $accessToken")
            }
        }
        ensureSuccess(response, "401 Unauthorized: Token expirado o inválido. Sesión bloqueada.")
        return response.bodyAsText().ifBlank { "200 OK - Recurso protegido obtenido exitosamente." }
    }

    private suspend fun ensureSuccess(response: HttpResponse, unauthorizedMessage: String) {
        if (response.status == HttpStatusCode.Unauthorized || response.status == HttpStatusCode.Forbidden) {
            throw UnauthorizedException(unauthorizedMessage, response.status.value)
        }
        if (!response.status.isSuccess()) {
            val errorBody = runCatching { response.bodyAsText() }.getOrNull().orEmpty().trim()
            val detail = if (errorBody.isNotBlank()) ": $errorBody" else ""
            throw IllegalStateException("Error HTTP ${response.status.value} (${response.status.description})$detail")
        }
    }

    companion object {
        const val DEFAULT_BASE_URL = "https://tu-backend.ejemplo.com"
    }
}
```

### 7.4 Repositorio con `KSafe` y Máquina de Estados (`BiometricSessionRepositoryImpl`)

```kotlin
// data/repository/BiometricSessionRepositoryImpl.kt
class BiometricSessionRepositoryImpl(
    private val ksafe: KSafe,
    private val remoteDataSource: BiometricRemoteDataSource,
    private val biometricAuthenticator: BiometricPromptAuthenticator,
) : BiometricSessionRepository {

    private val _sessionState = MutableStateFlow(resolveLockedOrUnregisteredState())
    override val sessionState: StateFlow<SessionState> = _sessionState.asStateFlow()

    init {
        getOrCreateDeviceId()
        remoteDataSource.syncRefreshCount(getRefreshCount())
    }

    override suspend fun enrollBiometrics(): Result<Unit> = runCatching {
        val deviceId = getOrCreateDeviceId()
        val enrollmentToken = remoteDataSource.fetchEnrollmentToken(
            deviceId = deviceId,
            deviceName = getPlatform().name,
        )
        ksafe.putDirect(KEY_ENROLLMENT_TOKEN, enrollmentToken)
        ksafe.deleteDirect(KEY_REFRESH_TOKEN)
        ksafe.putDirect(KEY_REFRESH_COUNT, 0)
        remoteDataSource.resetCounter()

        _sessionState.value = SessionState.Locked(isFirstUnlockPending = true)
    }

    override suspend fun unlockAndAuthenticate(): Result<Unit> = runCatching {
        val enrollmentToken = getEnrollmentToken()
        val refreshToken = getRefreshToken()

        if (enrollmentToken == null && refreshToken == null) {
            _sessionState.value = SessionState.Unregistered
            throw IllegalStateException("No existe un enrolamiento activo.")
        }

        val outcome = biometricAuthenticator.authenticate(
            title = "Autenticación Biométrica",
            subtitle = "Verifica tu rostro o huella para desbloquear la sesión",
        )
        if (outcome != BiometricAuthOutcome.Success) {
            throw BiometricAuthException(outcome)
        }

        val deviceId = getOrCreateDeviceId()
        try {
            if (refreshToken == null && enrollmentToken != null) {
                // Instancia 1: Canje de enrollmentToken por Token Inicial
                val tokenPair = remoteDataSource.requestInitialToken(enrollmentToken, deviceId)
                ksafe.deleteDirect(KEY_ENROLLMENT_TOKEN)
                ksafe.putDirect(KEY_REFRESH_TOKEN, tokenPair.refreshToken)
                ksafe.putDirect(KEY_REFRESH_COUNT, 0)

                _sessionState.value = SessionState.Unlocked(
                    accessToken = tokenPair.accessToken,
                    authStageDescription = "Autenticado vía Token Inicial",
                    refreshCount = 0,
                )
            } else if (refreshToken != null) {
                // Instancia 2+: Rotación de Refresh Token
                remoteDataSource.syncRefreshCount(getRefreshCount())
                val tokenPair = remoteDataSource.requestRefreshToken(refreshToken, deviceId)
                val newRefreshCount = getRefreshCount() + 1

                ksafe.deleteDirect(KEY_ENROLLMENT_TOKEN)
                ksafe.putDirect(KEY_REFRESH_TOKEN, tokenPair.refreshToken)
                ksafe.putDirect(KEY_REFRESH_COUNT, newRefreshCount)

                _sessionState.value = SessionState.Unlocked(
                    accessToken = tokenPair.accessToken,
                    authStageDescription = "Autenticado vía Refresh Token #$newRefreshCount",
                    refreshCount = newRefreshCount,
                )
            }
        } catch (e: UnauthorizedException) {
            // Refresh o enrollment revocado/expirado -> limpiar KSafe y volver a Unregistered
            resetEnrollment()
            throw UnauthorizedException(
                message = "Sesión revocada o expirada, inicia sesión nuevamente",
                statusCode = e.statusCode,
            )
        }
    }

    override suspend fun simulateProtectedApiRequest(forceUnauthorized: Boolean): Result<String> = runCatching {
        val current = _sessionState.value
        if (current !is SessionState.Unlocked) {
            lockSession()
            throw UnauthorizedException("La sesión está bloqueada.", 401)
        }
        try {
            remoteDataSource.executeProtectedRequest(
                accessToken = current.accessToken,
                simulateUnauthorized = forceUnauthorized,
            )
        } catch (e: UnauthorizedException) {
            lockSession()
            throw e
        }
    }

    override fun lockSession() {
        // Descarta el accessToken de RAM y pasa a Locked según lo que haya en KSafe
        _sessionState.value = resolveLockedOrUnregisteredState()
    }

    override fun resetEnrollment() {
        ksafe.deleteDirect(KEY_ENROLLMENT_TOKEN)
        ksafe.deleteDirect(KEY_REFRESH_TOKEN)
        ksafe.putDirect(KEY_REFRESH_COUNT, 0)
        remoteDataSource.resetCounter()
        _sessionState.value = SessionState.Unregistered
    }

    override fun openSecuritySettings() = biometricAuthenticator.openSecuritySettings()

    private fun resolveLockedOrUnregisteredState(): SessionState = when {
        getRefreshToken() != null -> SessionState.Locked(isFirstUnlockPending = false)
        getEnrollmentToken() != null -> SessionState.Locked(isFirstUnlockPending = true)
        else -> SessionState.Unregistered
    }

    private fun getEnrollmentToken(): String? =
        ksafe.getDirect(KEY_ENROLLMENT_TOKEN, "").takeIf { it.isNotBlank() }

    private fun getRefreshToken(): String? =
        ksafe.getDirect(KEY_REFRESH_TOKEN, "").takeIf { it.isNotBlank() }

    private fun getRefreshCount(): Int = ksafe.getDirect(KEY_REFRESH_COUNT, 0)

    private fun getOrCreateDeviceId(): String {
        val existing = ksafe.getDirect(KEY_DEVICE_ID, "").takeIf { it.isNotBlank() }
        if (existing != null) return existing
        val chars = "abcdef0123456789"
        val generated = "DEV_" + (1..12).map { chars[Random.nextInt(chars.length)] }.joinToString("")
        ksafe.putDirect(KEY_DEVICE_ID, generated)
        return generated
    }

    private companion object {
        const val KEY_ENROLLMENT_TOKEN = "ksafe_biometric_enrollment_token"
        const val KEY_REFRESH_TOKEN = "ksafe_biometric_refresh_token"
        const val KEY_REFRESH_COUNT = "ksafe_biometric_refresh_count"
        const val KEY_DEVICE_ID = "ksafe_biometric_device_id"
    }
}
```

---

## 8. Paso 4: Background Lock (`ON_STOP`) y Capa `presentation`

### 8.1 Observador de Ciclo de Vida Multiplataforma

Al pasar la app a segundo plano (`Lifecycle.Event.ON_STOP`), invoca `lockSession()` para descartar el `accessToken` de la memoria RAM:

```kotlin
// presentation/lifecycle/SessionLifecycleObserver.kt
@Composable
fun SessionLifecycleObserver(
    onAppBackgrounded: () -> Unit,
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnAppBackgrounded by rememberUpdatedState(onAppBackgrounded)

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                currentOnAppBackgrounded()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }
}
```

### 8.2 Integración en `ViewModel` y Pantalla Compose

- En `BiometricSessionViewModel`:
  - Observa `observeSessionState()` y expone `BiometricSessionState`.
  - Cuando `unlockWithBiometrics()` falla con `BiometricAuthException`, extrae `exception.outcome` en `state.biometricOutcome` para mostrar feedback específico en la vista `Locked`:
    - `Cancelled`: aviso de cancelación por el usuario.
    - `Lockout`: alerta de sensor bloqueado temporalmente por intentos fallidos.
    - `NoBiometricsEnrolled`: aviso + botón **"Abrir Ajustes de Seguridad de Android"** (`openSecuritySettings()`).
    - `HardwareUnavailable` / `Error`: mensaje de error contextual.
  - Cuando recibe `OnAppBackgrounded`, llama a `lockSession()` para purgar el `accessToken` de RAM.
- En `BiometricSessionScreen`:
  - Coloca `SessionLifecycleObserver(onAppBackgrounded = { viewModel.emitEvent(BiometricSessionEvent.OnAppBackgrounded) })` al inicio del Composable.
  - Renderiza según `when (val session = state.sessionState)`:
    - `SessionState.Unregistered` → botón *"1. Simular Login y Enrolar Biometría"*.
    - `SessionState.Locked` → banner de `BiometricAuthOutcome` (si existe), indicador de **INSTANCIA 1** (`isFirstUnlockPending == true`) vs **INSTANCIA 2+** (`isFirstUnlockPending == false`), y botón *"Desbloquear con Biometría / Rostro / Huella"*.
    - `SessionState.Unlocked` → origen de autenticación (*Token Inicial* vs *Refresh Token #N*), `accessToken` actual en RAM, botón *"Simular Petición API Protegida"* (con switch para probar `401` y bloqueo automático), botón *"Bloquear Sesión"* y botón *"Resetear Enrolamiento"*.

---

## 9. Paso 5: Inyección de Dependencias con Koin

### 9.1 Módulos por Plataforma (`PlatformModule`)

```kotlin
// androidMain: di/PlatformModule.android.kt
actual fun platformModule(): Module = module {
    single { KSafe(get()) }
    single {
        val context: Context = get()
        (context.applicationContext as? Application)?.let { CurrentActivityHolder.register(it) }
        BiometricPromptAuthenticator(context.applicationContext)
    }
}

// iosMain: di/PlatformModule.ios.kt
actual fun platformModule(): Module = module {
    single { KSafe() }
    single { BiometricPromptAuthenticator() }
}
```

### 9.2 Módulos Comunes (`DataModule`, `DomainModule`, `PresentationModule`)

Usa un flag `USE_MOCK_BACKEND` para poder probar la app sin backend o conectarla al backend real en una línea:

```kotlin
// commonMain: di/DataModule.kt
const val USE_MOCK_BACKEND = false // true = FakeBiometricRemoteDataSource, false = Ktor real

val dataModule = module {
    single {
        createBiometricHttpClient(
            sessionRepositoryProvider = { get<BiometricSessionRepository>() },
        )
    }
    singleOf(::FakeBiometricRemoteDataSource)
    single { KtorBiometricRemoteDataSource(httpClient = get()) }
    single<BiometricRemoteDataSource> {
        if (USE_MOCK_BACKEND) {
            get<FakeBiometricRemoteDataSource>()
        } else {
            get<KtorBiometricRemoteDataSource>()
        }
    }
    single<BiometricSessionRepository> {
        BiometricSessionRepositoryImpl(
            ksafe = get(),
            remoteDataSource = get(),
            biometricAuthenticator = get(),
        )
    }
}

// commonMain: di/DomainModule.kt
val domainModule = module {
    singleOf(::ObserveSessionStateUseCase)
    singleOf(::EnrollBiometricsUseCase)
    singleOf(::UnlockWithBiometricsUseCase)
    singleOf(::LockSessionUseCase)
    singleOf(::ResetEnrollmentUseCase)
    singleOf(::SimulateProtectedApiRequestUseCase)
    singleOf(::OpenSecuritySettingsUseCase)
}

// commonMain: di/PresentationModule.kt
val presentationModule = module {
    viewModelOf(::BiometricSessionViewModel)
}
```

---

## 10. Checklist de Pruebas y Problemas Comunes (Troubleshooting)

### Checklist de validación punta a punta
1. **Enrolamiento:** Con la app en `Unregistered`, pulsar enrolar → `POST /api/v1/auth/login` devuelve `enrollmentToken` → la app pasa a `Locked (INSTANCIA 1)`.
2. **Primer Desbloqueo (Instancia 1):** Pulsar desbloquear → aparece el prompt biométrico real (huella o rostro 2D) → al aprobar, llama a `POST /api/v1/auth/biometric/initial-token` → borra `enrollmentToken`, guarda `refreshToken` en `KSafe` y pasa a `Unlocked` mostrando el `accessToken` en RAM.
3. **Background Lock (`ON_STOP`):** Minimizar la app o apagar la pantalla → al volver, la sesión debe estar en `Locked (INSTANCIA 2+)` con el `accessToken` purgado de RAM.
4. **Siguientes Desbloqueos (Instancia 2+):** Desbloquear con biometría → llama a `POST /api/v1/auth/biometric/refresh` → rota el `refreshToken` en `KSafe` y muestra el nuevo `accessToken` en RAM (`Refresh Token #1`, `#2`, etc.).
5. **Endpoint protegido y Auto-Lock por 401:** Llamar a `GET /api/protected-resource` con `Bearer <accessToken>` → `200 OK`. Forzar `401` → la app se bloquea automáticamente (`Locked`) sin refrescar en segundo plano.
6. **Token revocado/expirado (`401`/`403` en refresh):** Si el backend rechaza el `refreshToken` con `401` o `403`, la app limpia `KSafe` y regresa a `Unregistered`.

### Problemas comunes y soluciones

| Síntoma / Error | Causa | Solución |
| :--- | :--- | :--- |
| Crash al abrir `BiometricPrompt` o `IllegalStateException: Theme.AppCompat` | `MainActivity` hereda de `ComponentActivity` o el tema del manifest no es AppCompat. | Heredar de `AppCompatActivity` y configurar `android:theme="@style/Theme.AppCompat.Light.NoActionBar"`. |
| `IllegalArgumentException: Negative text must not be set...` | Se combinó `DEVICE_CREDENTIAL` con `setNegativeButtonText(...)`. | Solo definir `setNegativeButtonText` cuando `DEVICE_CREDENTIAL` **no** está en `allowedAuthenticators`. |
| `NoTransformationFoundException` con `text/html` | El backend respondió `4xx`/`5xx` con `expectSuccess = false`, o ngrok interceptó con su página de advertencia. | Configurar `expectSuccess = true`, validar `status.isSuccess()` antes de `response.body()` y enviar `ngrok-skip-browser-warning: true` en `DefaultRequest`. |
| `ERR_NGROK_3004` (`503`) al usar ngrok local en Linux | Conflicto IPv6 (`localhost` → `::1`) o desajuste HTTP/HTTPS en el túnel. | Levantar el túnel apuntando explícitamente a IPv4: `ngrok http 127.0.0.1:8080`. |
| `401` inesperado en `/api/v1/auth/...` | Ruta inexistente que Spring redirige a `/error` (protegido por `anyRequest().authenticated()`). | Verificar que la URL del cliente coincida exactamente con `@RequestMapping` del controlador y que `/api/v1/auth/**` tenga `permitAll()`. |
