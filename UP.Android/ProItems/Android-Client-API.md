# API para cliente Android

## URL base

En desarrollo, la API se ejecuta en:

```text
https://localhost:7048
```

Desde un dispositivo Android físico, `localhost` apunta al propio dispositivo. Debes utilizar la dirección IP local de la computadora donde se ejecuta la API, por ejemplo:

```text
https://192.168.1.100:7048
```

La aplicación Android también deberá confiar en el certificado HTTPS de desarrollo o utilizar una configuración de desarrollo apropiada.

## Flujo principal de la aplicación

1. Obtener los estacionamientos.
2. Filtrar los estacionamientos disponibles.
3. Obtener los niveles para mostrar su ubicación.
4. Obtener los vehículos del usuario.
5. Crear una reserva.
6. Consultar la reserva creada.
7. Cancelar la reserva cuando sea necesario.

## DTOs Kotlin

### EstacionamientoDto

```kotlin
data class EstacionamientoDto(
	val estacionamientoId: Int,
	val nivelId: Int,
	val estado: Boolean?
)
```

### NiveleDto

```kotlin
data class NiveleDto(
	val nivelId: Int,
	val capacidad: Int?,
	val nombre: String?
)
```

### VehiculoDto

```kotlin
data class VehiculoDto(
	val vehiculoId: Int,
	val propietarioId: Int,
	val placa: String,
	val tipoVehiculoId: Int
)
```

### ReservacioneDto

```kotlin
data class ReservacioneDto(
	val reservacionId: Int,
	val estacionamientoId: Int,
	val usuarioId: Int
)
```

## Endpoints

### Obtener estacionamientos

```http
GET /api/Estacionamiento
```

Respuesta `200 OK`:

```json
[
  {
	"estacionamientoId": 1,
	"nivelId": 2,
	"estado": true
  },
  {
	"estacionamientoId": 2,
	"nivelId": 2,
	"estado": false
  }
]
```

El cliente Android puede filtrar los estacionamientos disponibles usando `estado == true`:

```kotlin
val disponibles = estacionamientos.filter { it.estado == true }
```

### Obtener un estacionamiento

```http
GET /api/Estacionamiento/{id}
```

Ejemplo:

```http
GET /api/Estacionamiento/1
```

Respuesta `200 OK`:

```json
{
  "estacionamientoId": 1,
  "nivelId": 2,
  "estado": true
}
```

Si no existe, devuelve `404 Not Found`.

### Obtener niveles

```http
GET /api/Nivele
```

Respuesta `200 OK`:

```json
[
  {
	"nivelId": 2,
	"capacidad": 50,
	"nombre": "Nivel 2"
  }
]
```

Para consultar un nivel específico:

```http
GET /api/Nivele/{id}
```

### Obtener vehículos

```http
GET /api/Vehiculo
```

Respuesta `200 OK`:

```json
[
  {
	"vehiculoId": 1,
	"propietarioId": 3,
	"placa": "ABC123",
	"tipoVehiculoId": 1
  }
]
```

Para consultar un vehículo específico:

```http
GET /api/Vehiculo/{id}
```

### Crear una reserva

```http
POST /api/Reservacione
Content-Type: application/json
```

Body:

```json
{
  "reservacionId": 0,
  "estacionamientoId": 1,
  "usuarioId": 3
}
```

Respuesta exitosa: `201 Created`.

```json
{
  "reservacionId": 1,
  "estacionamientoId": 1,
  "usuarioId": 3
}
```

Si el servicio no puede crear la reserva, actualmente devuelve `404 Not Found`.

### Obtener todas las reservas

```http
GET /api/Reservacione
```

Respuesta `200 OK`:

```json
[
  {
	"reservacionId": 1,
	"estacionamientoId": 1,
	"usuarioId": 3
  }
]
```

### Obtener una reserva

```http
GET /api/Reservacione/{id}
```

Ejemplo:

```http
GET /api/Reservacione/1
```

Respuesta `200 OK`:

```json
{
  "reservacionId": 1,
  "estacionamientoId": 1,
  "usuarioId": 3
}
```

Si no existe, devuelve `404 Not Found`.

### Actualizar una reserva

```http
PUT /api/Reservacione/{id}
Content-Type: application/json
```

Body:

```json
{
  "reservacionId": 1,
  "estacionamientoId": 2,
  "usuarioId": 3
}
```

Respuestas:

```text
200 OK       Reserva actualizada
404 NotFound Reserva inexistente
```

### Cancelar una reserva

```http
DELETE /api/Reservacione/{id}
```

Ejemplo:

```http
DELETE /api/Reservacione/1
```

Respuestas:

```text
200 OK       Reserva eliminada
404 NotFound Reserva inexistente
```

## Interfaz Retrofit

```kotlin
interface ParkingApi {

	@GET("api/Estacionamiento")
	suspend fun obtenerEstacionamientos(): Response<List<EstacionamientoDto>>

	@GET("api/Estacionamiento/{id}")
	suspend fun obtenerEstacionamiento(
		@Path("id") id: Int
	): Response<EstacionamientoDto>

	@GET("api/Nivele")
	suspend fun obtenerNiveles(): Response<List<NiveleDto>>

	@GET("api/Nivele/{id}")
	suspend fun obtenerNivel(
		@Path("id") id: Int
	): Response<NiveleDto>

	@GET("api/Vehiculo")
	suspend fun obtenerVehiculos(): Response<List<VehiculoDto>>

	@GET("api/Vehiculo/{id}")
	suspend fun obtenerVehiculo(
		@Path("id") id: Int
	): Response<VehiculoDto>

	@POST("api/Reservacione")
	suspend fun crearReserva(
		@Body reserva: ReservacioneDto
	): Response<ReservacioneDto>

	@GET("api/Reservacione")
	suspend fun obtenerReservas(): Response<List<ReservacioneDto>>

	@GET("api/Reservacione/{id}")
	suspend fun obtenerReserva(
		@Path("id") id: Int
	): Response<ReservacioneDto>

	@PUT("api/Reservacione/{id}")
	suspend fun actualizarReserva(
		@Path("id") id: Int,
		@Body reserva: ReservacioneDto
	): Response<Unit>

	@DELETE("api/Reservacione/{id}")
	suspend fun cancelarReserva(
		@Path("id") id: Int
	): Response<Unit>
}
```

## Códigos HTTP esperados

| Operación | Éxito | No encontrado |
|---|---:|---:|
| Obtener lista | `200 OK` | — |
| Obtener por ID | `200 OK` | `404 Not Found` |
| Crear reserva | `201 Created` | `404 Not Found` |
| Actualizar reserva | `200 OK` | `404 Not Found` |
| Cancelar reserva | `200 OK` | `404 Not Found` |

## Consideraciones actuales de la API

- No existe autenticación ni login.
- `GET /api/Vehiculo` devuelve actualmente los vehículos de todos los usuarios.
- `GET /api/Reservacione` devuelve actualmente todas las reservas.
- No existe un endpoint para consultar las reservas de un usuario específico.
- No existe un endpoint específico para consultar disponibilidad filtrada por nivel; el cliente filtra `estado == true`.
- `ReservacioneDto` no contiene fecha, hora de inicio ni hora de vencimiento.
- No se debe exponer `Contrasena` en DTOs de usuario cuando se agregue autenticación.
