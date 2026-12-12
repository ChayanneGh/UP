using UP.Infrastructure.Context;
using UP.Infrastructure.Entities;
using Microsoft.EntityFrameworkCore;

namespace UP.Application.Service;

public class EntradaSrv(IDbContextFactory<P4rquingContext> contextFactory)
{
    public virtual async Task<bool> Create(Entrada entrada)
    {
        await using var contexto = await contextFactory.CreateDbContextAsync();

        entrada.Placa = entrada.Placa.Trim().ToUpperInvariant();
        var entradaActivaEnEspacio = await contexto.Entradas.AnyAsync(e =>
            e.EstacionamientoId == entrada.EstacionamientoId &&
            e.Estado != false &&
            !contexto.Salidas.Any(s => s.EntradaId == e.EntradaId));

        var entradaActivaDelVehiculo = await contexto.Entradas.AnyAsync(e =>
            e.Placa == entrada.Placa &&
            e.Estado != false &&
            !contexto.Salidas.Any(s => s.EntradaId == e.EntradaId));

        if (entradaActivaEnEspacio || entradaActivaDelVehiculo)
            return false;

        contexto.Entradas.Add(entrada);
        return await contexto.SaveChangesAsync() > 0;
    }

    public virtual async Task<List<Entrada>> Read()
    {
        await using var contexto = await contextFactory.CreateDbContextAsync();
        return await contexto.Entradas.AsNoTracking().ToListAsync();
    }

    public virtual async Task<Entrada?> ReadOne(int id)
    {
        await using var contexto = await contextFactory.CreateDbContextAsync();
        return await contexto.Entradas.AsNoTracking().FirstOrDefaultAsync(e => e.EntradaId == id);
    }

    public virtual async Task<bool> Update(int id, Entrada entrada)
    {
        if (id != entrada.EntradaId) return false;

        await using var contexto = await contextFactory.CreateDbContextAsync();
        var existente = await contexto.Entradas.FirstOrDefaultAsync(e => e.EntradaId == id);
        if (existente is null) return false;

        existente.EstacionamientoId = entrada.EstacionamientoId;
        existente.UsuarioId = entrada.UsuarioId;
        existente.Placa = entrada.Placa.Trim().ToUpperInvariant();
        existente.Estado = entrada.Estado;
        return await contexto.SaveChangesAsync() > 0;
    }

    public virtual async Task<bool> Delete(int id)
    {
        await using var contexto = await contextFactory.CreateDbContextAsync();
        var entrada = await contexto.Entradas.FirstOrDefaultAsync(e => e.EntradaId == id);
        if (entrada is null) return false;

        contexto.Entradas.Remove(entrada);
        return await contexto.SaveChangesAsync() > 0;
    }
}
