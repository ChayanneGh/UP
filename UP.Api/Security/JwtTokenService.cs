using System.IdentityModel.Tokens.Jwt;
using System.Security.Claims;
using System.Text;
using Microsoft.IdentityModel.Tokens;
using UP.Infrastructure.Entities;

namespace UP.Api.Security;

public sealed class JwtTokenService(string key, string issuer, string audience)
{
    public string CreateToken(Usuario usuario)
    {
        var claims = new List<Claim>
        {
            new(JwtRegisteredClaimNames.Sub, usuario.UsuarioId.ToString()),
            new(ClaimTypes.Name, usuario.Nombre),
            new(ClaimTypes.NameIdentifier, usuario.UsuarioId.ToString())
        };

        if (!string.IsNullOrWhiteSpace(usuario.Rol?.Nombre))
            claims.Add(new Claim(ClaimTypes.Role, usuario.Rol.Nombre));

        var credentials = new SigningCredentials(
            new SymmetricSecurityKey(Encoding.UTF8.GetBytes(key)),
            SecurityAlgorithms.HmacSha256);
        var token = new JwtSecurityToken(
            issuer,
            audience,
            claims,
            expires: DateTime.UtcNow.AddHours(1),
            signingCredentials: credentials);

        return new JwtSecurityTokenHandler().WriteToken(token);
    }
}