using Microsoft.AspNetCore.Components.WebAssembly.Hosting;
using UP.BlazorApp.Client.Authentication;

var builder = WebAssemblyHostBuilder.CreateDefault(args);

var apiBaseUrl = builder.Configuration["ApiBaseUrl"]
    ?? "https://upapi20261128171959-g3fufbd3fnbuakee.mexicocentral-01.azurewebsites.net/";

builder.Services.AddScoped<ClientSession>();
builder.Services.AddScoped(sp => new HttpClient(new BearerTokenHandler(
    sp.GetRequiredService<ClientSession>())
{
    InnerHandler = new HttpClientHandler()
})
{
    BaseAddress = new Uri(apiBaseUrl, UriKind.Absolute)
});

await builder.Build().RunAsync();
