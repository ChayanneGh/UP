using Microsoft.EntityFrameworkCore;
using UP.Infrastructure.Context;
using UP.Infrastructure.Entities;

namespace UP.Application.Service;

public class ReservacioneSrv(IDbContextFactory<P4rquingContext> contextFactory)
{
    public virtual async Task<bool> Create(Reservacione reservacion)
    {
        await using var contexto = await contextFactory.CreateDbContextAsync();

        var reservaDuplicada = await contexto.Reservaciones.AnyAsync(r =>
            r.EstacionamientoId == reservacion.EstacionamientoId &&
            r.UsuarioId == reservacion.UsuarioId);

        if (reservaDuplicada)
            return false;

        contexto.Reservaciones.Add(reservacion);
        return await contexto.SaveChangesAsync() > 0;
    }

    public virtual async Task<List<Reservacione>> Read()
    {
        await using var contexto = await contextFactory.CreateDbContextAsync();
        return await contexto.Reservaciones.AsNoTracking().ToListAsync();
    }

    public virtual async Task<Reservacione?> ReadOne(int id)
    {
        await using var contexto = await contextFactory.CreateDbContextAsync();
        return await contexto.Reservaciones.AsNoTracking().FirstOrDefaultAsync(e => e.ReservacionId == id);
    }

    public virtual async Task<bool> Update(int id, Reservacione reservacion)
    {
        if (id != reservacion.ReservacionId) return false;

        await using var contexto = await contextFactory.CreateDbContextAsync();
        var existente = await contexto.Reservaciones.FirstOrDefaultAsync(r => r.ReservacionId == id);
        if (existente is null) return false;

        existente.EstacionamientoId = reservacion.EstacionamientoId;
        existente.UsuarioId = reservacion.UsuarioId;
        return await contexto.SaveChangesAsync() > 0;
    }

    public virtual async Task<bool> Delete(int id)
    {
        await using var contexto = await contextFactory.CreateDbContextAsync();
        var reservacion = await contexto.Reservaciones.FirstOrDefaultAsync(e => e.ReservacionId == id);
        if (reservacion is null) return false;
        contexto.Reservaciones.Remove(reservacion);
        return await contexto.SaveChangesAsync() > 0;
    }
}
