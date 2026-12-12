using System.Net.Http.Headers;

namespace UP.BlazorApp.Client.Authentication;

public sealed record LoginRequest(string Identifier, string Contrasena);

public sealed record LoginResponse(
    int UsuarioId,
    string Nombre,
    int? RolId,
    string Rol,
    string Token);

public sealed class ClientSession
{
    public LoginResponse? User { get; private set; }

    public bool IsAuthenticated => User is not null && !string.IsNullOrWhiteSpace(User.Token);

    public bool IsAdministrator =>
        string.Equals(User?.Rol, "Administrador", StringComparison.OrdinalIgnoreCase);

    public void SignIn(LoginResponse user) => User = user;

    public void SignOut() => User = null;
}

public sealed class BearerTokenHandler(ClientSession session) : DelegatingHandler
{
    protected override Task<HttpResponseMessage> SendAsync(
        HttpRequestMessage request,
        CancellationToken cancellationToken)
    {
        if (session.IsAuthenticated)
        {
            request.Headers.Authorization = new AuthenticationHeaderValue(
                "Bearer",
                session.User!.Token);
        }

        return base.SendAsync(request, cancellationToken);
    }
}
