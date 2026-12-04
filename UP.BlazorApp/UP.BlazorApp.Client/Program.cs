using Microsoft.AspNetCore.Components.WebAssembly.Hosting;

var builder = WebAssemblyHostBuilder.CreateDefault(args);

var apiBaseUrl = builder.Configuration["ApiBaseUrl"]
    ?? "https://upapi20261128171959-g3fufbd3fnbuakee.mexicocentral-01.azurewebsites.net/";
builder.Services.AddScoped(_ => new HttpClient
{
    BaseAddress = new Uri(apiBaseUrl, UriKind.Absolute)
});

await builder.Build().RunAsync();
