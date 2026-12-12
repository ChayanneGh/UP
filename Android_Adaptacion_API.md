# Cambios requeridos en el cliente Android

## Objetivo

Adaptar `UP.Android` a la API actualizada de `UP.Api`, que ahora:

- Autentica usuarios mediante `POST /api/Usuario/login`.
- Usa contraseñas almacenadas como hashes de ASP.NET Core Identity.
- Protege los endpoints con JWT Bearer.
- Devuelve `401 Unauthorized` cuando el token falta o es inválido.
- Devuelve `403 Forbidden` cuando el usuario autenticado no tiene el rol requerido.
- Ya no debe exponer ni consumir contraseñas desde `GET /api/Usuario`.

La aplicación Android debe dejar de intentar autenticar localmente o asumir que los endpoints son públicos.

## Estado actual detectado

### `ParkingApi.kt`

Actualmente declara operaciones para estacionamientos, niveles, vehículos y reservaciones, pero no tiene un endpoint de login ni contratos para la respuesta JWT.

### `RetrofitClient.kt`

Crea un `OkHttpClient` sin interceptor de autenticación. Por tanto, las solicitudes posteriores al login no incluyen:

```http
Authorization: Bearer <token>
```

### `ParkingRepository.kt`

Convierte los errores generales en mensajes HTTP, pero no diferencia adecuadamente:

- `401`: sesión ausente, expirada o token inválido.
- `403`: sesión válida sin permisos suficientes.
- `409`: conflicto de negocio, por ejemplo una reserva duplicada.

### Modelos

Los modelos actuales deben revisarse para que representen únicamente los DTOs publicados por la API. No se debe agregar `Contrasena` a modelos de lectura ni guardar contraseñas en preferencias, base local o logs.

## 1. Agregar contratos de autenticación

Crear modelos similares a los siguientes:

```kotlin
data class LoginRequest(
	val identifier: String,
	val contrasena: String
)

data class LoginResponse(
	val usuarioId: Int,
	val nombre: String,
	val rolId: Int?,
	val rol: String,
	val token: String
)
```

Los nombres JSON deben coincidir con `LoginRequestDto` y `LoginResponseDto` de la API. Si se configura Gson con una política distinta de nombres, usar `@SerializedName` explícitamente.

No crear un modelo de usuario que contenga una propiedad `contrasena` para respuestas de la API.

## 2. Agregar el endpoint de login

En `ParkingApi.kt`:

```kotlin
@POST("api/Usuario/login")
suspend fun iniciarSesion(
	@Body request: LoginRequest
): Response<LoginResponse>
```

El login es el único endpoint de usuario que debe ser público. No se debe intentar resolver el login descargando `GET /api/Usuario`.

## 3. Crear una sesión segura en memoria

Crear una clase, por ejemplo `SessionManager`, que mantenga en memoria:

- Token JWT.
- `usuarioId`.
- Nombre.
- Rol.
- Estado autenticado.

Requisitos:

- No guardar la contraseña.
- No escribir el token en logs.
- Limpiar el token al cerrar sesión.
- Limpiar el token al recibir una respuesta `401`.
- Validar que el token no esté vacío antes de considerar autenticada la sesión.

Para persistir la sesión entre reinicios, usar almacenamiento seguro de Android, preferiblemente `EncryptedSharedPreferences` o una solución equivalente basada en Android Keystore. No usar `SharedPreferences` sin cifrado para tokens de producción.

## 4. Agregar interceptor Bearer en OkHttp

El cliente Retrofit debe agregar el token a todas las solicitudes protegidas:

```kotlin
class BearerInterceptor(
	private val sessionManager: SessionManager
) : Interceptor {
	override fun intercept(chain: Interceptor.Chain): Response {
		val token = sessionManager.token
		val request = chain.request().newBuilder()

		if (!token.isNullOrBlank()) {
			request.header("Authorization", "Bearer $token")
		}

		return chain.proceed(request.build())
	}
}
```

No agregar el header a una solicitud de login si no existe token; el servidor permite `POST /api/Usuario/login` sin autenticación.

El `RetrofitClient` debe recibir o construir una única instancia compartida de `SessionManager` y registrar el interceptor:

```kotlin
OkHttpClient.Builder()
	.addInterceptor(BearerInterceptor(sessionManager))
	.connectTimeout(15, TimeUnit.SECONDS)
	.readTimeout(20, TimeUnit.SECONDS)
	.writeTimeout(20, TimeUnit.SECONDS)
	.build()
```

No crear un `Retrofit` diferente por cada pantalla. El cliente HTTP debe ser singleton o mantenerse en el alcance de la aplicación.

## 5. Implementar login en el repositorio

Agregar al `ParkingRepository` un método que:

1. Valide que identificador y contraseña no estén vacíos.
2. Llame a `api.iniciarSesion(...)`.
3. Verifique que la respuesta sea exitosa.
4. Verifique que el token no esté vacío.
5. Guarde la sesión solamente después de recibir una respuesta válida.
6. Devuelva un resultado controlado para la UI.

Ejemplo conceptual:

```kotlin
suspend fun iniciarSesion(
	identifier: String,
	contrasena: String
): ApiResult<LoginResponse> = safeApiCall("Usuario o contraseña incorrectos") {
	api.iniciarSesion(LoginRequest(identifier.trim(), contrasena))
}
```

La contraseña solo debe existir en memoria durante la llamada de login y debe limpiarse de los campos de UI después de procesarla cuando sea posible.

## 6. Manejar correctamente los códigos HTTP

Actualizar `ParkingRepository.executeCall` para mapear como mínimo:

| Código | Significado | Acción Android |
|---|---|---|
| `200-299` | Operación exitosa | Procesar respuesta |
| `400` | Solicitud inválida | Mostrar validación al usuario |
| `401` | No autenticado o token inválido | Limpiar sesión y navegar al login |
| `403` | Autenticado pero sin permisos | Mostrar mensaje de permisos; no repetir automáticamente |
| `404` | Recurso inexistente | Mostrar mensaje específico |
| `409` | Conflicto de negocio | Mostrar conflicto y refrescar datos |
| `500` | Error del servidor | Mostrar mensaje genérico y registrar detalle técnico solo localmente |

No mostrar al usuario el cuerpo completo de excepciones del servidor. No mostrar tokens, headers ni contraseñas en mensajes o logs.

El `ApiResult` debería conservar el código HTTP y, opcionalmente, un tipo de error:

```kotlin
enum class ApiErrorType {
	Unauthorized,
	Forbidden,
	Validation,
	NotFound,
	Conflict,
	Network,
	Server,
	Unknown
}
```

## 7. Aplicar autorización en la navegación

La API actual exige autenticación para los endpoints protegidos. La UI Android debe:

- Mostrar la pantalla de login al iniciar si no existe una sesión válida.
- Ocultar acciones administrativas si el rol no es `Administrador`.
- No confiar únicamente en la UI: la API sigue siendo la autoridad final.
- Si llega `403`, mostrar un mensaje como: `No tiene permisos para realizar esta operación.`
- Si llega `401`, cerrar sesión y regresar al login.

Los roles deben compararse de forma consistente con el valor emitido por la API:

```kotlin
session.rol.equals("Administrador", ignoreCase = true)
```

No usar únicamente el número del rol como regla de seguridad, porque la autorización real se valida en el backend.

## 8. Revisar endpoints consumidos

Los endpoints que actualmente usa Android deben conservar autenticación Bearer:

```text
GET    /api/Estacionamiento
GET    /api/Estacionamiento/{id}
GET    /api/Nivele
GET    /api/Nivele/{id}
GET    /api/Vehiculo
GET    /api/Vehiculo/{id}
GET    /api/Reservacione
GET    /api/Reservacione/{id}
POST   /api/Reservacione
PUT    /api/Reservacione/{id}
DELETE /api/Reservacione/{id}
```

Antes de implementar cada operación, confirmar en los controladores de la API si requiere un rol concreto. El cliente no debe asumir que `GET`, `POST`, `PUT` y `DELETE` tienen los mismos permisos.

## 9. Revisar los DTOs de reservaciones

Verificar que `ReservacioneDto` coincida con el contrato actual del backend:

- `ReservacionId`.
- `EstacionamientoId`.
- `UsuarioId`.

No permitir que un usuario modifique desde Android campos sensibles que el backend deba determinar, como el usuario autenticado, el propietario de la reserva o estados administrativos.

Cuando la API disponga de DTOs especializados, preferir contratos como:

```text
CrearReservacionRequest
ActualizarReservacionRequest
ReservacionResponse
```

en lugar de reutilizar una entidad completa para todas las operaciones.

## 10. Configuración de la URL

Mantener la URL de la API fuera del código de las pantallas. La configuración actual se genera mediante `BuildConfig.BASE_URL` y debe conservarse con una URL que termine en `/`.

Para producción:

```text
https://upapi20261128171959-g3fufbd3fnbuakee.mexicocentral-01.azurewebsites.net/
```

Requisitos:

- Usar únicamente HTTPS.
- Configurar una URL distinta para debug si se necesita apuntar a un backend local.
- No usar `http://` en release.
- No incluir claves JWT del servidor en la aplicación Android. El cliente solo recibe el token emitido por la API.

## 11. Seguridad de contraseñas

El cliente Android no debe:

- Comparar contraseñas localmente.
- Descargar usuarios para validar credenciales.
- Esperar que `Contrasena` venga en `GET /api/Usuario`.
- Guardar contraseñas en texto plano.
- Enviar hashes generados por Android como sustituto del login.

La API es responsable de comparar `qwer1234` u otra contraseña contra el hash de ASP.NET Core Identity. Android solo envía la contraseña por HTTPS al endpoint de login.

## 12. Estado de sesión y logout

Agregar una acción de logout que:

1. Limpie el token del `SessionManager`.
2. Limpie los datos del usuario y rol.
3. Limpie la navegación hacia la pantalla de login.
4. Retire cualquier dato sensible de ViewModels que ya no deba permanecer en memoria.

No es necesario enviar la contraseña ni el token a un endpoint de logout si la API no implementa revocación. La expiración del JWT y el borrado local deben ser suficientes para el flujo actual.

## 13. Pruebas requeridas

Agregar o completar pruebas unitarias para:

- Login exitoso guarda el token.
- Login con credenciales inválidas devuelve `401`.
- El interceptor agrega el header Bearer.
- La solicitud de login no falla cuando aún no hay token.
- `401` limpia la sesión.
- `403` produce un error de permisos y no cierra sesión automáticamente.
- `409` se muestra como conflicto de negocio.
- Logout elimina el token.
- No se serializa ni registra ninguna contraseña en los modelos de respuesta.
- La URL de producción usa HTTPS y termina en `/`.

Pruebas instrumentadas recomendadas:

- Abrir la app sin sesión y verificar navegación al login.
- Iniciar sesión con un usuario normal.
- Intentar una operación administrativa y verificar `403`.
- Crear, consultar y cancelar una reservación con token válido.
- Expirar o invalidar el token y verificar regreso al login.
- Verificar comportamiento sin red y con timeout.

## 14. Orden recomendado de implementación

1. Crear `LoginRequest`, `LoginResponse` y `SessionManager`.
2. Agregar `POST /api/Usuario/login` a `ParkingApi`.
3. Registrar el interceptor Bearer en `RetrofitClient`.
4. Implementar login y logout en el repositorio y ViewModel.
5. Actualizar navegación y pantallas Compose.
6. Actualizar `ApiResult` para `401`, `403` y `409`.
7. Revisar DTOs y eliminar cualquier contraseña de respuestas.
8. Confirmar configuración HTTPS por variante de build.
9. Agregar pruebas unitarias e instrumentadas.
10. Compilar debug y release, ejecutar pruebas y probar contra la API publicada.

## Criterios de aceptación

La adaptación se considera terminada cuando:

- Android inicia sesión exclusivamente mediante `/api/Usuario/login`.
- Las llamadas protegidas incluyen `Authorization: Bearer`.
- No se descargan ni comparan contraseñas en el cliente.
- `401` y `403` tienen comportamientos diferentes y correctos.
- Los permisos de la API se respetan aunque la UI oculte acciones.
- El token no se expone en logs ni se almacena de forma insegura.
- El flujo de reservaciones funciona con un token válido.
- Las pruebas pasan en debug y release.
