using System.Net;
using System.Net.Http.Headers;
using UP.BlazorApp.Client.Authentication;

namespace UP.BlazorApp.Client.Tests;

public sealed class ClientAuthTests
{
    [Fact]
    public void Session_TracksAdministratorAndCanSignOut()
    {
        var session = new ClientSession();
        var response = new LoginResponse(7, "Ana", 1, "Administrador", "jwt-token");

        session.SignIn(response);

        Assert.True(session.IsAuthenticated);
        Assert.True(session.IsAdministrator);
        Assert.Same(response, session.User);

        session.SignOut();

        Assert.False(session.IsAuthenticated);
        Assert.False(session.IsAdministrator);
        Assert.Null(session.User);
    }

    [Fact]
    public async Task BearerTokenHandler_AddsTokenWhenSessionIsAuthenticated()
    {
        var session = new ClientSession();
        session.SignIn(new LoginResponse(7, "Ana", 1, "Administrador", "jwt-token"));
        var recorder = new RecordingHandler();
        using var client = new HttpClient(new BearerTokenHandler(session)
        {
            InnerHandler = recorder
        });

        using var response = await client.GetAsync("https://example.test/api/Usuario");

        Assert.Equal(HttpStatusCode.NoContent, response.StatusCode);
        Assert.Equal("Bearer", recorder.Authorization?.Scheme);
        Assert.Equal("jwt-token", recorder.Authorization?.Parameter);
    }

    [Fact]
    public async Task BearerTokenHandler_DoesNotAddTokenWithoutSession()
    {
        var recorder = new RecordingHandler();
        using var client = new HttpClient(new BearerTokenHandler(new ClientSession())
        {
            InnerHandler = recorder
        });

        await client.GetAsync("https://example.test/api/Usuario");

        Assert.Null(recorder.Authorization);
    }

    private sealed class RecordingHandler : HttpMessageHandler
    {
        public AuthenticationHeaderValue? Authorization { get; private set; }

        protected override Task<HttpResponseMessage> SendAsync(
            HttpRequestMessage request,
            CancellationToken cancellationToken)
        {
            Authorization = request.Headers.Authorization;
            return Task.FromResult(new HttpResponseMessage(HttpStatusCode.NoContent));
        }
    }
}
