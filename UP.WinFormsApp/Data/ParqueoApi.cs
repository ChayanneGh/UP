using System.Net;
using System.Net.Http.Json;
using System.Net.Http.Headers;

namespace UP.WinFormsApp.Data;

public sealed class UsuarioSesion
{
    public int UsuarioId { get; set; }
    public string Nombre { get; set; } = string.Empty;
    public int RolId { get; set; }
    public string Rol { get; set; } = string.Empty;
    public string Token { get; set; } = string.Empty;
}

internal sealed class BearerTokenHandler(UsuarioSesion session) : DelegatingHandler
{
    protected override Task<HttpResponseMessage> SendAsync(
        HttpRequestMessage request,
        CancellationToken cancellationToken)
    {
        if (!string.IsNullOrWhiteSpace(session.Token))
            request.Headers.Authorization = new AuthenticationHeaderValue("Bearer", session.Token);

        return base.SendAsync(request, cancellationToken);
    }
}

public sealed class EspacioDisponible
{
    public int EstacionamientoId { get; set; }
    public int NivelId { get; set; }
    public string Nivel { get; set; } = string.Empty;
    public bool Reservado { get; set; }
    public bool Disponible { get; set; }
}

public sealed class ReservacionItem
{
    public int ReservacionId { get; set; }
    public int EspacioId { get; set; }
    public int UsuarioId { get; set; }
    public string UsuarioNombre { get; set; } = string.Empty;
}

public sealed record ResultadoSalida(
    int EntradaId,
    string Placa,
    int EspacioId,
    DateTime HoraEntrada,
    DateTime HoraSalida,
    decimal Monto,
    int HorasCobradas);

/// <summary>
/// Cliente de los endpoints DTO publicados por UP.Api.
/// La aplicación de escritorio no accede directamente a la base de datos.
/// </summary>
public static class ParqueoApi
{
    private static HttpClient? _cliente;
    private static UsuarioSesion? _sesion;

    public static async Task<UsuarioSesion?> LoginAsync(string usuario, string contrasena)
    {
        using var cliente = CrearCliente();
        using var respuesta = await cliente.PostAsJsonAsync(
            "api/Usuario/login", new LoginRequest(usuario, contrasena));

        if (respuesta.StatusCode == HttpStatusCode.Unauthorized)
            return null;

        await VerificarAsync(respuesta);
        var login = await respuesta.Content.ReadFromJsonAsync<LoginResponse>();
        if (login is null || string.IsNullOrWhiteSpace(login.Token))
            return null;

        _sesion = new UsuarioSesion
        {
            UsuarioId = login.UsuarioId,
            Nombre = login.Nombre,
            RolId = login.RolId ?? 0,
            Rol = login.Rol,
            Token = login.Token
        };

        _cliente = new HttpClient(new BearerTokenHandler(_sesion)
        {
            InnerHandler = new HttpClientHandler()
        })
        {
            BaseAddress = new Uri(ApiConfig.BaseUrl, UriKind.Absolute),
            Timeout = TimeSpan.FromSeconds(30)
        };

        return _sesion;
    }

    public static void SignOut()
    {
        _cliente?.Dispose();
        _cliente = null;
        _sesion = null;
    }

    public static async Task<List<EspacioDisponible>> ObtenerDisponibilidadAsync()
    {
        var espacios = await ObtenerAsync<List<EstacionamientoDto>>("api/Estacionamiento") ?? [];
        var niveles = await ObtenerAsync<List<NiveleDto>>("api/Nivele") ?? [];
        var reservas = await ObtenerAsync<List<ReservacioneDto>>("api/Reservacione") ?? [];
        var nivelPorId = niveles.ToDictionary(x => x.NivelId, x => x.Nombre ?? $"Nivel {x.NivelId}");

        return espacios.Select(espacio => new EspacioDisponible
        {
            EstacionamientoId = espacio.EstacionamientoId,
            NivelId = espacio.NivelId,
            Nivel = nivelPorId.GetValueOrDefault(espacio.NivelId, $"Nivel {espacio.NivelId}"),
            Reservado = reservas.Any(x => x.EstacionamientoId == espacio.EstacionamientoId),
            Disponible = espacio.Estado == true
        }).ToList();
    }

    public static async Task<List<ReservacionItem>> ObtenerReservacionesAsync()
    {
        var reservas = await ObtenerAsync<List<ReservacioneDto>>("api/Reservacione") ?? [];

        return reservas.Select(reserva => new ReservacionItem
        {
            ReservacionId = reserva.ReservacionId,
            EspacioId = reserva.EstacionamientoId,
            UsuarioId = reserva.UsuarioId,
            UsuarioNombre = $"Usuario {reserva.UsuarioId}"
        }).ToList();
    }

    public static async Task<int> RegistrarEntradaAsync(string placa, int espacioId, int usuarioId = 0)
    {
        var entrada = new EntradaDto
        {
            HoraEntrada = DateTime.Now,
            EstacionamientoId = espacioId,
            UsuarioId = usuarioId,
            Placa = placa.ToUpperInvariant(),
            Estado = true
        };

        await EnviarAsync(HttpMethod.Post, "api/Entrada", entrada);
        var entradas = await ObtenerAsync<List<EntradaDto>>("api/Entrada") ?? [];
        return entradas.Where(x => x.Placa.Equals(entrada.Placa, StringComparison.OrdinalIgnoreCase))
            .OrderByDescending(x => x.EntradaId)
            .Select(x => x.EntradaId)
            .FirstOrDefault();
    }

    public static async Task<ResultadoSalida> RegistrarSalidaAsync(string placa)
    {
        var entradas = await ObtenerAsync<List<EntradaDto>>("api/Entrada") ?? [];
        var salidas = await ObtenerAsync<List<SalidaDto>>("api/Salida") ?? [];
        var entrada = entradas.LastOrDefault(x =>
            x.Placa.Equals(placa, StringComparison.OrdinalIgnoreCase) &&
            !salidas.Any(s => s.EntradaId == x.EntradaId));

        if (entrada is null || entrada.HoraEntrada is null)
            throw new InvalidOperationException("No existe una entrada activa para esa placa.");

        var horaSalida = DateTime.Now;
        await EnviarAsync(HttpMethod.Post, "api/Salida", new SalidaDto
        {
            HoraSalida = horaSalida,
            EntradaId = entrada.EntradaId
        });

        var horas = Math.Max(1, (int)Math.Ceiling((horaSalida - entrada.HoraEntrada.Value).TotalHours));
        var tarifas = await ObtenerAsync<List<TarifaDto>>("api/Tarifa") ?? [];
        var tarifa = tarifas.Where(x => x.EsActiva != false)
            .OrderByDescending(x => x.VigenciaInicio)
            .FirstOrDefault();

        return new ResultadoSalida(
            entrada.EntradaId,
            entrada.Placa,
            entrada.EstacionamientoId,
            entrada.HoraEntrada.Value,
            horaSalida,
            horas * (tarifa?.TarifaHora ?? 0m),
            horas);
    }

    public static async Task<int> ConfirmarReservaAsync(int reservacionId, int usuarioId = 0)
    {
        var reserva = await ObtenerAsync<ReservacioneDto>($"api/Reservacione/{reservacionId}")
            ?? throw new InvalidOperationException("La reservación no existe.");

        var entradaId = await RegistrarEntradaAsync(
            $"RES-{reservacionId}", reserva.EstacionamientoId, usuarioId == 0 ? reserva.UsuarioId : usuarioId);

        await EnviarAsync(HttpMethod.Delete, $"api/Reservacione/{reservacionId}");
        return entradaId;
    }

    private static bool Coincide(string valor, string buscado) =>
        valor.Equals(buscado, StringComparison.OrdinalIgnoreCase);

    private static async Task<T?> ObtenerAsync<T>(string ruta)
    {
        using var respuesta = await Cliente.GetAsync(ruta);
        await VerificarAsync(respuesta);
        return await respuesta.Content.ReadFromJsonAsync<T>();
    }

    private static async Task EnviarAsync<T>(HttpMethod metodo, string ruta, T contenido)
    {
        using var solicitud = new HttpRequestMessage(metodo, ruta)
        {
            Content = JsonContent.Create(contenido)
        };
        using var respuesta = await Cliente.SendAsync(solicitud);
        await VerificarAsync(respuesta);
    }

    private static async Task EnviarAsync(HttpMethod metodo, string ruta)
    {
        using var respuesta = await Cliente.SendAsync(new HttpRequestMessage(metodo, ruta));
        await VerificarAsync(respuesta);
    }

    private static async Task VerificarAsync(HttpResponseMessage respuesta)
    {
        if (respuesta.IsSuccessStatusCode)
            return;

        if (respuesta.StatusCode == HttpStatusCode.Unauthorized)
            throw new UnauthorizedAccessException("La API rechazó la operación.");

        if (respuesta.StatusCode == HttpStatusCode.Forbidden)
            throw new UnauthorizedAccessException(
                "El usuario inició sesión, pero no tiene permisos para esta operación.");

        var cuerpo = await respuesta.Content.ReadAsStringAsync();
        throw new InvalidOperationException(
            $"La API respondió {(int)respuesta.StatusCode} ({respuesta.ReasonPhrase}). " +
            (string.IsNullOrWhiteSpace(cuerpo) ? string.Empty : cuerpo));
    }

    private static HttpClient Cliente =>
        _cliente ?? throw new InvalidOperationException("Debe iniciar sesión antes de usar la API.");

    private static HttpClient CrearCliente() => new()
    {
        BaseAddress = new Uri(ApiConfig.BaseUrl, UriKind.Absolute),
        Timeout = TimeSpan.FromSeconds(30)
    };
}