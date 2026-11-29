using Microsoft.EntityFrameworkCore;
using UP.Infrastructure.Context;
using UP.Infrastructure.Entities;

namespace UP.Application.Service;

public class RoleSrv(IDbContextFactory<P4rquingContext> contextFactory)
{
    public virtual async Task<bool> Create(Role role)
    {
        await using var contexto = await contextFactory.CreateDbContextAsync();
        contexto.Roles.Add(role);
        return await contexto.SaveChangesAsync() > 0;
    }

    public virtual async Task<List<Role>> Read()
    {
        await using var contexto = await contextFactory.CreateDbContextAsync();
        return await contexto.Roles.AsNoTracking().ToListAsync();
    }

    public virtual async Task<Role?> ReadOne(int id)
    {
        await using var contexto = await contextFactory.CreateDbContextAsync();
        return await contexto.Roles.AsNoTracking().FirstOrDefaultAsync(e => e.RolId == id);
    }

    public virtual async Task<bool> Update(int id, Role role)
    {
        if (id != role.RolId) return false;
        await using var contexto = await contextFactory.CreateDbContextAsync();
        contexto.Roles.Update(role);
        return await contexto.SaveChangesAsync() > 0;
    }

    public virtual async Task<bool> Delete(int id)
    {
        await using var contexto = await contextFactory.CreateDbContextAsync();
        var role = await contexto.Roles.FirstOrDefaultAsync(e => e.RolId == id);
        if (role is null) return false;
        contexto.Roles.Remove(role);
        return await contexto.SaveChangesAsync() > 0;
    }
}
