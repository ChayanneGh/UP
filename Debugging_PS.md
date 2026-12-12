# Revisión de debugging y seguridad de UP

Revisión estática de los proyectos `UP.Api`, `UP.Application`, `UP.Infrastructure`, `UP.WinFormsApp`, `UP.BlazorApp`, `UP.BlazorApp.Client` y `UP.Android`.

## Hallazgos críticos

### 1. Contraseñas expuestas y almacenadas en texto plano

**Causa:** `UsuarioDto` contiene `Contrasena` (`UP.Api/DTOs/ApiDtos.cs:55-63`), `EntityDtoMappings.ToDto` la devuelve (`UP.Api/DTOs/EntityDtoMappings.cs:104-105`) y WinForms descarga todos los usuarios para autenticar localmente (`UP.WinFormsApp/Data/ParqueoApi.cs:52-58`). La entidad la almacena directamente (`UP.Infrastructure/Entities/Usuario.cs:20`).

**Cambio mínimo:** mover el login al servidor, almacenar hashes con `PasswordHasher<TUser>`, eliminar `Contrasena` de DTOs de lectura y devolver únicamente una respuesta de sesión segura.

### 2. API pública sin autenticación ni autorización

**Causa:** `Program.cs` solamente llama `UseAuthorization` (`UP.Api/Program.cs:53`); no registra autenticación y los controladores no tienen `[Authorize]`.

**Impacto:** cualquier persona puede crear, modificar o eliminar usuarios, roles, tarifas, entradas, salidas y reservas.

**Cambio mínimo:** registrar JWT/cookie authentication, agregar `AddAuthorization`, usar `UseAuthentication` antes de `UseAuthorization`, y proteger controladores y operaciones administrativas con `[Authorize]` y `[Authorize(Roles = "Administrador")]`.

### 3. Mass assignment

**Causa:** el cliente puede enviar `UsuarioId`, `RolId`, `Contrasena` y `EsActivo` (`UP.Api/DTOs/ApiDtos.cs:55-63`); el mapeo los copia y los servicios usan `DbSet.Update` (`UP.Application/Service/UsuarioSrv.cs:28-33`).

**Cambio mínimo:** separar DTOs de creación, actualización y lectura; el servidor debe controlar ID, rol, estado y permisos; cargar la entidad existente y cambiar únicamente campos permitidos.

### 4. Fallback inseguro de roles en Blazor

**Causa:** `CrearUsuario.razor` carga roles administrativos locales cuando falla la API (`UP.BlazorApp/UP.BlazorApp.Client/Pages/CrearUsuario.razor:145-162`).

**Cambio mínimo:** no usar roles administrativos como fallback; mostrar error y bloquear el formulario hasta obtener roles válidos del servidor.

## Errores de lógica y concurrencia

### 5. Disponibilidad ignora el estado del estacionamiento

`VerDisponibilidad.razor` (`:275-292`) no utiliza `item.Estado`, por lo que un espacio inactivo puede mostrarse como disponible. WinForms sí usa el estado, pero no descuenta reservas (`ParqueoApi.cs:82-89`).

**Cambio mínimo:** comprobar `Estado == true` y tratar las reservas como no disponibles; centralizar la regla en un endpoint de disponibilidad de la API.

### 6. Entradas duplicadas

`EntradaSrv.Create` (`UP.Application/Service/EntradaSrv.cs:9-14`) inserta sin comprobar que el espacio esté libre, activo, que la placa no tenga una entrada activa o que las entidades relacionadas existan.

**Cambio mínimo:** validar en servidor y proteger la operación con transacción/restricciones de base de datos.

### 7. Múltiples salidas para la misma entrada

`SalidaSrv.Create` (`UP.Application/Service/SalidaSrv.cs:9-14`) no verifica si ya existe una salida. Los clientes hacen una comprobación previa, vulnerable a condiciones de carrera.

**Cambio mínimo:** validar dentro de la API y agregar una restricción única para `Salida.EntradaId` si el dominio permite una sola salida.

### 8. Selección de entrada obsoleta en clientes

WinForms y Blazor descargan entradas y salidas, eligen localmente una entrada activa y luego hacen POST (`ParqueoApi.cs:126-142`; `RegistraSalida.razor:234-249`). Otro operador puede cerrar la entrada entre ambas operaciones.

**Cambio mínimo:** crear una operación de dominio en el backend que busque la entrada activa, valide, registre la salida y confirme todo en una transacción.

### 9. Importe calculado en el cliente

WinForms y Blazor calculan el importe localmente (`ParqueoApi.cs:144-157`; `RegistraSalida.razor:253-267`).

**Cambio mínimo:** calcular tarifa, duración y monto en la API; crear la transacción de pago en la misma operación.

### 10. Tarifa futura puede aplicarse antes de su vigencia

Los clientes ordenan por `VigenciaInicio`, pero no filtran `VigenciaInicio <= horaSalida` (`ParqueoApi.cs:145-148`; `RegistraSalida.razor:255-258`). También se ignora `TarifaDia`.

**Cambio mínimo:** mover la selección de tarifa al backend y filtrar por fecha efectiva.

### 11. Actualizaciones completas y errores 500

Varios servicios usan `Update(entidad)` sin cargar la fila ni comprobar existencia (`UsuarioSrv`, `EntradaSrv`, `SalidaSrv`, `EstacionamientoSrv`, `ReservacioneSrv`).

**Cambio mínimo:** cargar la entidad, devolver 404 si no existe y actualizar únicamente propiedades permitidas.

### 12. Estado de entrada ignorado

La disponibilidad determina entradas activas únicamente por ausencia de salida (`VerDisponibilidad.razor:240-244`; `ParqueoApi.cs:130-133`), sin filtrar `Entrada.Estado`.

**Cambio mínimo:** incluir `Estado == true` en el filtro y, preferiblemente, calcular disponibilidad en la API.

## Problemas de seguridad y exposición de información

### 13. DTOs devuelven demasiados datos

`GET /api/Usuario` devuelve RNE, teléfono, correo y contraseña (`UsuarioController.cs:21-22`; `EntityDtoMappings.cs:104-105`).

**Cambio mínimo:** usar DTOs específicos por caso, como `UsuarioOptionDto`, y nunca devolver contraseñas.

### 14. Mensajes de error revelan información interna

Blazor y WinForms muestran `Exception.Message` y cuerpos de error (`CrearUsuario.razor:212-215`; `RegistraSalida.razor:280-283`; `VerDisponibilidad.razor:308-310`; `Form1.cs:59-64`; `ParqueoApi.cs:206-209`).

**Cambio mínimo:** mostrar mensajes genéricos al usuario, registrar detalles con `ILogger` y devolver `ProblemDetails` controlados.

### 15. OpenAPI y Scalar expuestos en producción

`Program.cs` siempre ejecuta `MapOpenApi` y `MapScalarApiReference` (`UP.Api/Program.cs:47-48`).

**Cambio mínimo:** limitar ambos a `IsDevelopment()` o protegerlos con autenticación.

### 16. `AllowedHosts` demasiado permisivo

`UP.Api/appsettings.json:17` usa `"AllowedHosts": "*"`.

**Cambio mínimo:** declarar únicamente los hosts reales de la API y desarrollo.

### 17. Fechas controladas por los clientes

WinForms y Blazor envían `DateTime.Now` para entrada y salida (`ParqueoApi.cs:111,137`; `RegistraSalida.razor:244`), aunque SQL tiene valores predeterminados.

**Cambio mínimo:** generar las fechas en el servidor usando UTC/`DateTimeOffset` y no aceptar esos campos desde el cliente.

### 18. Android sin autenticación

`ParkingApi.kt` expone consultas y modificaciones de reservas sin token (`UP.Android/.../ParkingApi.kt:15-64`); `RetrofitClient.kt` no tiene interceptor de autenticación.

**Cambio mínimo:** implementar autenticación en la API, guardar el token de forma segura y agregar interceptor Bearer en OkHttp.

### 19. Backup de Android sin reglas explícitas

El manifiesto permite backup (`AndroidManifest.xml:8-14`) y los archivos de reglas están sin configurar (`data_extraction_rules.xml`, `backup_rules.xml`).

**Cambio mínimo:** desactivar backup si se almacenan credenciales/tokens o excluir explícitamente datos sensibles.

### 20. Release Android sin optimización

`UP.Android/app/build.gradle.kts:27-32` desactiva la optimización en release.

**Cambio mínimo:** configurar R8/ProGuard y reglas necesarias para Retrofit/Gson.

## Código innecesario y mantenibilidad

### 21. URLs duplicadas

La URL de producción está repetida en `ApiConfig.cs`, `UP.BlazorApp.Client/Program.cs` y `UP.Android/app/build.gradle.kts`.

**Cambio mínimo:** centralizar configuración por entorno y validar que release use HTTPS.

### 22. Consultas completas innecesarias

Los clientes descargan tablas completas de usuarios, entradas, salidas y reservas (`ParqueoApi.cs`, `VerDisponibilidad.razor`, `RegistraSalida.razor`).

**Cambio mínimo:** crear endpoints especializados como `GET /api/Disponibilidad`, `GET /api/Entradas/activas` y `GET /api/Usuarios/opciones`, con paginación cuando corresponda.

### 23. Manejadores vacíos en WinForms

`Form1.cs:73-92` contiene eventos sin lógica (`Form1_Load`, `label1_Click`, `label2_Click`, `textBox2_TextChanged`, `textBox1_TextChanged`).

**Cambio mínimo:** eliminar manejadores y conexiones del diseñador si no son necesarios.

## Prioridad de corrección

1. Contraseñas y login server-side.
2. Autenticación y autorización de la API.
3. Eliminación de mass assignment.
4. Protección contra entradas/salidas/reservas duplicadas y condiciones de carrera.
5. Cálculo de tarifas y transacciones en el backend.
6. Corrección del estado de disponibilidad.
7. Eliminación de filtraciones de errores y DTOs excesivos.
8. Restricción de OpenAPI/Scalar.
9. Configuración centralizada, backup y optimización Android.
10. Eliminación de código y consultas innecesarias.
