using System.Net;
using System.Net.Http.Json;
using System.Text.Json.Serialization;

namespace UP.WinFormsApp.Data;

// ─── DTOs de sesión ───────────────────────────────────────────────────────────
public sealed class UsuarioSesion
{
    public int UsuarioId { get; set; }
    public string Nombre { get; set; } = string.Empty;
    public int RolId { get; set; }
    public string Rol { get; set; } = string.Empty;
}

// ─── DTOs de respuesta para la UI ─────────────────────────────────────────────
public sealed class EspacioDisponible
{
    public int EstacionamientoId { get; set; }
    public int NivelId { get; set; }
    public string Nivel { get; set; } = string.Empty;
    public bool Reservado { get; set; }
}

public sealed class ReservacionItem
{
    public int ReservacionId { get; set; }
    public int EspacioId { get; set; }
    public int UsuarioId { get; set; }
    public string UsuarioNombre { get; set; } = string.Empty;
}

public sealed class UsuarioItem
{
    public int UsuarioId { get; set; }
    public string Nombre { get; set; } = string.Empty;
    public string? Correo { get; set; }
    public string? Rne { get; set; }
    public int? RolId { get; set; }
    [JsonPropertyName("contrasena")]
    public string? Contrasena { get; set; }
    public bool? EsActivo { get; set; }
}

public sealed record ResultadoSalida(
    int EntradaId,
    string Placa,
    int EspacioId,
    DateTime HoraEntrada,
    DateTime HoraSalida,
    decimal Monto,
    int HorasCobradas);

// ─── Entidades crudas del API (mapeo 1:1 con las entidades EF) ────────────────
internal sealed class ApiEstacionamiento
{
    public int EstacionamientoId { get; set; }
    public int NivelId { get; set; }
    public bool? Estado { get; set; }
}

internal sealed class ApiNivel
{
    public int NivelId { get; set; }
    public string? Nombre { get; set; }
}

internal sealed class ApiEntrada
{
    public int EntradaId { get; set; }
    public DateTime? HoraEntrada { get; set; }
    [JsonPropertyName("estacionamientoId")]
    public int EspacioId { get; set; }
    public int UsuarioId { get; set; }
    public string Placa { get; set; } = string.Empty;
    public bool? Estado { get; set; }
}

internal sealed class ApiReservacion
{
    public int ReservacionId { get; set; }
    [JsonPropertyName("estacionamientoId")]
    public int EspacioId { get; set; }
    public int UsuarioId { get; set; }
}

internal sealed class ApiTarifa
{
    public int TarifaId { get; set; }
    public decimal TarifaHora { get; set; }
    public decimal TarifaDia { get; set; }
    public DateTime VigenciaInicio { get; set; }
    public bool? EsActiva { get; set; }
}

internal sealed class ApiRole
{
    public int RolId { get; set; }
    public string Nombre { get; set; } = string.Empty;
}

/// <summary>
/// Cliente HTTP que usa los endpoints CRUD básicos del API de Azure.
/// NO depende del CajaController (que solo existe localmente).
/// Endpoints usados: api/Usuario, api/Estacionamiento, api/Entrada,
///                   api/Nivele, api/Reservacione, api/Salida, api/Tarifa, api/Role
/// </summary>
public static class ParqueoApi
{
    private static readonly HttpClient Cliente = new()
    {
        BaseAddress = new Uri(ApiConfig.BaseUrl),
        Timeout = TimeSpan.FromSeconds(30)
    };

    // ─── LOGIN ────────────────────────────────────────────────────────────────
    // Usa GET api/Usuario, busca por Nombre, Correo o Rne y valida contraseña.
    public static async Task<UsuarioSesion?> LoginAsync(string usuario, string contrasena)
    {
        try
        {
            var usuarios = await GetListAsync<UsuarioItem>("api/Usuario");

            var encontrado = usuarios.FirstOrDefault(u =>
                (u.EsActivo ?? true) &&
                u.Contrasena == contrasena &&
                (string.Equals(u.Nombre, usuario, StringComparison.OrdinalIgnoreCase) ||
                 string.Equals(u.Correo, usuario, StringComparison.OrdinalIgnoreCase) ||
                 string.Equals(u.Rne, usuario, StringComparison.OrdinalIgnoreCase)));

            if (encontrado is null)
                return null;

            var rolNombre = await ObtenerNombreRolAsync(encontrado.RolId ?? 0);

            return new UsuarioSesion
            {
                UsuarioId = encontrado.UsuarioId,
                Nombre = encontrado.Nombre,
                RolId = encontrado.RolId ?? 0,
                Rol = rolNombre
            };
        }
        catch (HttpRequestException ex)
        {
            throw new InvalidOperationException(
                $"No se pudo conectar con el servidor.\nURL: {ApiConfig.BaseUrl}\n\nDetalle: {ex.Message}", ex);
        }
        catch (TaskCanceledException)
        {
            throw new InvalidOperationException(
                $"La solicitud tardó demasiado (timeout 30 s).\nURL: {ApiConfig.BaseUrl}");
        }
    }

    // ─── DISPONIBILIDAD ───────────────────────────────────────────────────────
    public static async Task<List<EspacioDisponible>> ObtenerDisponibilidadAsync()
    {
        var espacios = await GetListAsync<ApiEstacionamiento>("api/Estacionamiento");
        var entradas = await GetListAsync<ApiEntrada>("api/Entrada");
        var niveles  = await GetListAsync<ApiNivel>("api/Nivele");
        var reservas = await GetListAsync<ApiReservacion>("api/Reservacione");

        var ocupados   = entradas.Where(e => e.Estado == true).Select(e => e.EspacioId).ToHashSet();
        var reservados = reservas.Select(r => r.EspacioId).ToHashSet();
        var nivelMap   = niveles.ToDictionary(n => n.NivelId, n => n.Nombre ?? string.Empty);

        return espacios
            .Where(e => (e.Estado ?? true) && !ocupados.Contains(e.EstacionamientoId))
            .OrderBy(e => e.NivelId)
            .ThenBy(e => e.EstacionamientoId)
            .Select(e => new EspacioDisponible
            {
                EstacionamientoId = e.EstacionamientoId,
                NivelId = e.NivelId,
                Nivel = nivelMap.GetValueOrDefault(e.NivelId, string.Empty),
                Reservado = reservados.Contains(e.EstacionamientoId)
            })
            .ToList();
    }

    // ─── RESERVACIONES ────────────────────────────────────────────────────────
    public static async Task<List<ReservacionItem>> ObtenerReservacionesAsync()
    {
        var reservas = await GetListAsync<ApiReservacion>("api/Reservacione");
        var usuarios = await GetListAsync<UsuarioItem>("api/Usuario");
        var usuMap   = usuarios.ToDictionary(u => u.UsuarioId, u => u.Nombre);

        return reservas
            .OrderBy(r => r.ReservacionId)
            .Select(r => new ReservacionItem
            {
                ReservacionId = r.ReservacionId,
                EspacioId = r.EspacioId,
                UsuarioId = r.UsuarioId,
                UsuarioNombre = usuMap.GetValueOrDefault(r.UsuarioId, $"Usuario {r.UsuarioId}")
            })
            .ToList();
    }

    // ─── USUARIOS ─────────────────────────────────────────────────────────────
    public static async Task<List<UsuarioItem>> ObtenerUsuariosAsync()
        => await GetListAsync<UsuarioItem>("api/Usuario");

    // ─── REGISTRAR ENTRADA ────────────────────────────────────────────────────
    public static async Task<int> RegistrarEntradaAsync(string placa, int espacioId, int usuarioId = 0)
    {
        var payload = new
        {
            entradaId = 0,
            horaEntrada = DateTime.Now,
            estacionamientoId = espacioId,
            usuarioId = usuarioId > 0 ? usuarioId : 1,
            placa = placa.Trim().ToUpperInvariant(),
            estado = true
        };

        using var respuesta = await Cliente.PostAsJsonAsync("api/Entrada", payload);
        await VerificarAsync(respuesta);
        return 0;
    }

    // ─── REGISTRAR SALIDA ─────────────────────────────────────────────────────
    public static async Task<ResultadoSalida> RegistrarSalidaAsync(string placa)
    {
        placa = placa.Trim().ToUpperInvariant();

        var entradas = await GetListAsync<ApiEntrada>("api/Entrada");
        var entrada  = entradas.FirstOrDefault(e => e.Placa == placa && (e.Estado ?? false));

        if (entrada is null)
            throw new InvalidOperationException($"No hay una entrada activa para la placa {placa}.");

        var tarifas = await GetListAsync<ApiTarifa>("api/Tarifa");
        var tarifa  = tarifas
            .Where(t => t.EsActiva ?? false)
            .OrderByDescending(t => t.VigenciaInicio)
            .FirstOrDefault();

        if (tarifa is null)
            throw new InvalidOperationException("No hay una tarifa activa configurada.");

        var horaEntrada   = entrada.HoraEntrada ?? DateTime.Now;
        var horaSalida    = DateTime.Now;
        var horas         = Math.Max(0, (horaSalida - horaEntrada).TotalHours);
        var horasCobradas = Math.Max(1, (int)Math.Ceiling(horas));
        decimal monto;

        if (horas >= 24 && tarifa.TarifaDia > 0)
            monto = (int)Math.Ceiling(horas / 24) * tarifa.TarifaDia;
        else
            monto = horasCobradas * tarifa.TarifaHora;

        // Registrar salida
        using var salidaResp = await Cliente.PostAsJsonAsync("api/Salida",
            new { salidaId = 0, horaSalida, entradaId = entrada.EntradaId });
        await VerificarAsync(salidaResp);

        // Marcar entrada como inactiva
        using var entradaResp = await Cliente.PutAsJsonAsync($"api/Entrada/{entrada.EntradaId}",
            new { entrada.EntradaId, entrada.HoraEntrada, estacionamientoId = entrada.EspacioId,
                  entrada.UsuarioId, entrada.Placa, estado = false });
        // No propagamos error del PUT; la salida ya fue creada.

        return new ResultadoSalida(
            entrada.EntradaId, entrada.Placa, entrada.EspacioId,
            horaEntrada, horaSalida, monto, horasCobradas);
    }

    // ─── CONFIRMAR RESERVA ────────────────────────────────────────────────────
    public static async Task<int> ConfirmarReservaAsync(int reservacionId)
    {
        var reservas = await GetListAsync<ApiReservacion>("api/Reservacione");
        var reserva  = reservas.FirstOrDefault(r => r.ReservacionId == reservacionId)
                       ?? throw new InvalidOperationException("La reservación ya no existe.");

        await RegistrarEntradaAsync(string.Empty, reserva.EspacioId, reserva.UsuarioId);

        using var del = await Cliente.DeleteAsync($"api/Reservacione/{reservacionId}");
        return 0;
    }

    // ─── INTERNOS ─────────────────────────────────────────────────────────────
    private static async Task<string> ObtenerNombreRolAsync(int rolId)
    {
        try
        {
            var roles = await GetListAsync<ApiRole>("api/Role");
            return roles.FirstOrDefault(r => r.RolId == rolId)?.Nombre ?? string.Empty;
        }
        catch
        {
            return rolId switch { 1 => "Administrador", 2 => "Operador", 3 => "Usuario", _ => string.Empty };
        }
    }

    private static async Task<List<T>> GetListAsync<T>(string url)
    {
        using var resp = await Cliente.GetAsync(url);
        await VerificarAsync(resp);
        return await resp.Content.ReadFromJsonAsync<List<T>>() ?? [];
    }

    private static async Task VerificarAsync(HttpResponseMessage respuesta)
    {
        if (respuesta.IsSuccessStatusCode) return;

        var url = respuesta.RequestMessage?.RequestUri?.ToString() ?? "(desconocida)";

        if (respuesta.StatusCode == HttpStatusCode.NotFound)
            throw new InvalidOperationException($"Endpoint no encontrado (404).\nURL: {url}");

        throw new InvalidOperationException(await LeerMensajeAsync(respuesta));
    }

    private static async Task<string> LeerMensajeAsync(HttpResponseMessage respuesta)
    {
        try
        {
            var error = await respuesta.Content.ReadFromJsonAsync<ErrorApi>();
            if (!string.IsNullOrWhiteSpace(error?.Mensaje)) return error!.Mensaje;
        }
        catch { }
        return $"La API respondió {(int)respuesta.StatusCode} ({respuesta.ReasonPhrase}).";
    }

    private sealed record ErrorApi(string? Mensaje);
}
