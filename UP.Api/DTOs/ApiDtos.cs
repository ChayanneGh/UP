namespace UP.Api.DTOs;

public sealed record EntradaDto(
    int EntradaId,
    DateTime? HoraEntrada,
    int EstacionamientoId,
    int UsuarioId,
    string Placa,
    bool? Estado);

public sealed record EstacionamientoDto(
    int EstacionamientoId,
    int NivelId,
    bool? Estado);

public sealed record NiveleDto(
    int NivelId,
    int? Capacidad,
    string? Nombre);

public sealed record ReservacioneDto(
    int ReservacionId,
    int EstacionamientoId,
    int UsuarioId);

public sealed record RoleDto(
    int RolId,
    string Nombre);

public sealed record SalidaDto(
    int SalidaId,
    DateTime? HoraSalida,
    int EntradaId);

public sealed record TarifaDto(
    int TarifaId,
    decimal TarifaHora,
    decimal TarifaDia,
    DateTime VigenciaInicio,
    bool? EsActiva);

public sealed record TiposVehiculoDto(
    int TipoVehiculoId,
    string Nombre);

public sealed record TransaccioneDto(
    int TransaccionId,
    int TarifaId,
    int EntradaId,
    int SalidaId,
    int UsuarioId,
    decimal Monto,
    DateTime? Fecha);

public sealed record UsuarioDto(
    int UsuarioId,
    int? RolId,
    string Nombre,
    string Rne,
    string Telefono,
    string Correo,
    bool? EsActivo);

public sealed record UsuarioCreateDto(
    int? RolId,
    string Nombre,
    string Rne,
    string Telefono,
    string Correo,
    string Contrasena,
    bool? EsActivo);

public sealed record UsuarioUpdateDto(
    string Nombre,
    string Rne,
    string Telefono,
    string Correo,
    string? Contrasena,
    bool? EsActivo);

public sealed record LoginRequestDto(string Identifier, string Contrasena);

public sealed record LoginResponseDto(int UsuarioId, string Nombre, int? RolId, string Rol, string Token);

public sealed record VehiculoDto(
    int VehiculoId,
    int PropietarioId,
    string Placa,
    int TipoVehiculoId);
