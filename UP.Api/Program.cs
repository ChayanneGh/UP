using Microsoft.EntityFrameworkCore;
using Scalar.AspNetCore;
using System.Text.Json.Serialization;
using UP.Application.Service;
using UP.Infrastructure.Context;

var builder = WebApplication.CreateBuilder(args);

var connectionString = builder.Configuration.GetConnectionString("AzureConnection");

builder.Services.AddCors(options =>
{
    options.AddPolicy("BlazorClient", policy =>
    {
        var corsOrigins = builder.Configuration.GetSection("Cors:AllowedOrigins")
            .GetChildren()
            .Select(section => section.Value)
            .Where(origin => !string.IsNullOrWhiteSpace(origin))
            .Cast<string>()
            .ToArray();

        if (corsOrigins.Length > 0)
        {
            policy.WithOrigins(corsOrigins)
                .AllowAnyHeader()
                .AllowAnyMethod();
        }
        else
        {
            policy.AllowAnyOrigin()
                .AllowAnyHeader()
                .AllowAnyMethod();
        }
    });
});

builder.Services.AddControllers()
    .AddJsonOptions(options =>
    {
        options.JsonSerializerOptions.ReferenceHandler = ReferenceHandler.IgnoreCycles;
    });

builder.Services.AddOpenApi();

builder.Services.AddDbContextFactory<P4rquingContext>(options =>
    options.UseSqlServer(connectionString));

builder.Services.AddScoped<EntradaSrv>();
builder.Services.AddScoped<SalidaSrv>();
builder.Services.AddScoped<EstacionamientoSrv>();
builder.Services.AddScoped<NiveleSrv>();
builder.Services.AddScoped<ReservacioneSrv>();
builder.Services.AddScoped<RoleSrv>();
builder.Services.AddScoped<TarifaSrv>();
builder.Services.AddScoped<TiposVehiculoSrv>();
builder.Services.AddScoped<TransaccioneSrv>();
builder.Services.AddScoped<UsuarioSrv>();
builder.Services.AddScoped<VehiculoSrv>();

var app = builder.Build();

app.MapOpenApi();
app.MapScalarApiReference();

app.UseHttpsRedirection();
app.UseCors("BlazorClient");
app.UseAuthorization();

app.MapControllers();

app.Run();
