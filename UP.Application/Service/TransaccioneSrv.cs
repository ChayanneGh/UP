using Microsoft.EntityFrameworkCore;
using UP.Infrastructure.Context;
using UP.Infrastructure.Entities;

namespace UP.Application.Service;

public class TransaccioneSrv(IDbContextFactory<P4rquingContext> contextFactory)
{
    public virtual async Task<bool> Create(Transaccione transaccion)
    {
        await using var contexto = await contextFactory.CreateDbContextAsync();
        contexto.Transacciones.Add(transaccion);
        return await contexto.SaveChangesAsync() > 0;
    }

    public virtual async Task<List<Transaccione>> Read()
    {
        await using var contexto = await contextFactory.CreateDbContextAsync();
        return await contexto.Transacciones.AsNoTracking().ToListAsync();
    }

    public virtual async Task<Transaccione?> ReadOne(int id)
    {
        await using var contexto = await contextFactory.CreateDbContextAsync();
        return await contexto.Transacciones.AsNoTracking().FirstOrDefaultAsync(e => e.TransaccionId == id);
    }

    public virtual async Task<bool> Update(int id, Transaccione transaccion)
    {
        if (id != transaccion.TransaccionId) return false;
        await using var contexto = await contextFactory.CreateDbContextAsync();
        contexto.Transacciones.Update(transaccion);
        return await contexto.SaveChangesAsync() > 0;
    }

    public virtual async Task<bool> Delete(int id)
    {
        await using var contexto = await contextFactory.CreateDbContextAsync();
        var transaccion = await contexto.Transacciones.FirstOrDefaultAsync(e => e.TransaccionId == id);
        if (transaccion is null) return false;
        contexto.Transacciones.Remove(transaccion);
        return await contexto.SaveChangesAsync() > 0;
    }
}
