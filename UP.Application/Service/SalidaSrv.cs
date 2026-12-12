using UP.Infrastructure.Context;
using UP.Infrastructure.Entities;
using Microsoft.EntityFrameworkCore;

namespace UP.Application.Service;

public class SalidaSrv(IDbContextFactory<P4rquingContext> contextFactory)
{
    public virtual async Task<bool> Create(Salida salida)
    {
        await using var contexto = await contextFactory.CreateDbContextAsync();

        var salidaExistente = await contexto.Salidas
            .AnyAsync(s => s.EntradaId == salida.EntradaId);

        if (salidaExistente)
            return false;

        contexto.Salidas.Add(salida);
        return await contexto.SaveChangesAsync() > 0;
    }
    public virtual async Task<List<Salida>> Read()
    {
        await using var contexto = await contextFactory.CreateDbContextAsync();

        return await contexto.Salidas
            .AsNoTracking()
            .ToListAsync();
    }
    public virtual async Task<Salida?> ReadOne(int Id)
    {
        await using var contexto = await contextFactory.CreateDbContextAsync();

        return await contexto.Salidas
            .AsNoTracking()
            .FirstOrDefaultAsync(e => e.SalidaId == Id);
    }
    public virtual async Task<bool> Update(int Id, Salida salida)
    {
        if (Id != salida.SalidaId) return false;

        await using var contexto = await contextFactory.CreateDbContextAsync();
        var existente = await contexto.Salidas.FirstOrDefaultAsync(s => s.SalidaId == Id);
        if (existente is null) return false;

        existente.EntradaId = salida.EntradaId;
        existente.HoraSalida = salida.HoraSalida;
        return await contexto.SaveChangesAsync() > 0;
    }
    public virtual async Task<bool> Delete(int Id)
    {
        await using var contexto = await contextFactory.CreateDbContextAsync();

        var salida = await contexto.Salidas.FirstOrDefaultAsync(e => e.SalidaId == Id);

        if (salida is null) return false;

        contexto.Salidas.Remove(salida);
        return await contexto.SaveChangesAsync() > 0;
    }
}
