using Microsoft.EntityFrameworkCore;
using Microsoft.AspNetCore.Identity;
using UP.Infrastructure.Context;
using UP.Infrastructure.Entities;

namespace UP.Application.Service;

public class UsuarioSrv(
    IDbContextFactory<P4rquingContext> contextFactory,
    IPasswordHasher<Usuario> passwordHasher)
{
    public virtual async Task<bool> Create(Usuario usuario)
    {
        await using var contexto = await contextFactory.CreateDbContextAsync();
        usuario.Contrasena = passwordHasher.HashPassword(usuario, usuario.Contrasena);
        contexto.Usuarios.Add(usuario);
        return await contexto.SaveChangesAsync() > 0;
    }

    public virtual async Task<Usuario?> VerifyCredentials(string identifier, string password)
    {
        await using var contexto = await contextFactory.CreateDbContextAsync();
        var usuario = await contexto.Usuarios
            .Include(e => e.Rol)
            .AsNoTracking()
            .FirstOrDefaultAsync(e => e.EsActivo != false &&
                (e.Nombre == identifier || e.Rne == identifier || e.Correo == identifier));

        if (usuario is null || passwordHasher.VerifyHashedPassword(usuario, usuario.Contrasena, password)
            == PasswordVerificationResult.Failed)
            return null;

        return usuario;
    }

    public virtual async Task<List<Usuario>> Read()
    {
        await using var contexto = await contextFactory.CreateDbContextAsync();
        return await contexto.Usuarios.AsNoTracking().ToListAsync();
    }

    public virtual async Task<Usuario?> ReadOne(int id)
    {
        await using var contexto = await contextFactory.CreateDbContextAsync();
        return await contexto.Usuarios.AsNoTracking().FirstOrDefaultAsync(e => e.UsuarioId == id);
    }

    public virtual async Task<bool> Update(int id, Usuario usuario)
    {
        await using var contexto = await contextFactory.CreateDbContextAsync();
        var existente = await contexto.Usuarios.FirstOrDefaultAsync(e => e.UsuarioId == id);
        if (existente is null) return false;

        existente.Nombre = usuario.Nombre;
        existente.Rne = usuario.Rne;
        existente.Telefono = usuario.Telefono;
        existente.Correo = usuario.Correo;
        existente.EsActivo = usuario.EsActivo;

        if (!string.IsNullOrWhiteSpace(usuario.Contrasena))
            existente.Contrasena = passwordHasher.HashPassword(existente, usuario.Contrasena);

        return await contexto.SaveChangesAsync() > 0;
    }

    public virtual async Task<bool> Delete(int id)
    {
        await using var contexto = await contextFactory.CreateDbContextAsync();
        var usuario = await contexto.Usuarios.FirstOrDefaultAsync(e => e.UsuarioId == id);
        if (usuario is null) return false;
        contexto.Usuarios.Remove(usuario);
        return await contexto.SaveChangesAsync() > 0;
    }
}
