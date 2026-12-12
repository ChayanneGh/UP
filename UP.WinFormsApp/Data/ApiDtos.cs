namespace UP.WinFormsApp.Data;

// Contratos alineados con los DTOs publicados por UP.Api.
public sealed class UsuarioDto
{
    public int UsuarioId { get; set; }
    public int? RolId { get; set; }
    public string Nombre { get; set; } = string.Empty;
    public string Rne { get; set; } = string.Empty;
    public string Telefono { get; set; } = string.Empty;
    public string Correo { get; set; } = string.Empty;
    public bool? EsActivo { get; set; }
}

public sealed record LoginRequest(string Identifier, string Contrasena);

public sealed record LoginResponse(
    int UsuarioId,
    string Nombre,
    int? RolId,
    string Rol,
    string Token);

public sealed class RoleDto
{
    public int RolId { get; set; }
    public string Nombre { get; set; } = string.Empty;
}

public sealed class EstacionamientoDto
{
    public int EstacionamientoId { get; set; }
    public int NivelId { get; set; }
    public bool? Estado { get; set; }
}

public sealed class NiveleDto
{
    public int NivelId { get; set; }
    public int? Capacidad { get; set; }
    public string? Nombre { get; set; }
}

public sealed class ReservacioneDto
{
    public int ReservacionId { get; set; }
    public int EstacionamientoId { get; set; }
    public int UsuarioId { get; set; }
}

public sealed class EntradaDto
{
    public int EntradaId { get; set; }
    public DateTime? HoraEntrada { get; set; }
    public int EstacionamientoId { get; set; }
    public int UsuarioId { get; set; }
    public string Placa { get; set; } = string.Empty;
    public bool? Estado { get; set; }
}

public sealed class SalidaDto
{
    public int SalidaId { get; set; }
    public DateTime? HoraSalida { get; set; }
    public int EntradaId { get; set; }
}

public sealed class TarifaDto
{
    public int TarifaId { get; set; }
    public decimal TarifaHora { get; set; }
    public decimal TarifaDia { get; set; }
    public DateTime VigenciaInicio { get; set; }
    public bool? EsActiva { get; set; }
}
