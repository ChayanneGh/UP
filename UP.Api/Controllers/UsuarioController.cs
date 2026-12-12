using Microsoft.AspNetCore.Mvc;
using Microsoft.AspNetCore.Authorization;
using System.Security.Claims;
using UP.Api.Security;
using UP.Api.DTOs;
using UP.Application.Service;
using UP.Infrastructure.Entities;

namespace UP.Api.Controllers;

[Route("api/[controller]")]
[ApiController]
[Authorize(Roles = "Administrador")]
public class UsuarioController(UsuarioSrv service) : ControllerBase
{
    [HttpPost("login")]
    [AllowAnonymous]
    public async Task<IActionResult> Login([FromBody] LoginRequestDto request, [FromServices] JwtTokenService tokenService)
    {
        var usuario = await service.VerifyCredentials(request.Identifier, request.Contrasena);
        if (usuario is null) return Unauthorized();

        var token = tokenService.CreateToken(usuario);
        return Ok(new LoginResponseDto(usuario.UsuarioId, usuario.Nombre, usuario.RolId,
            usuario.Rol?.Nombre ?? string.Empty, token));
    }

    [HttpPost]
    public async Task<IActionResult> Post([FromBody] UsuarioCreateDto dto)
    {
        var entity = dto.ToEntity();
        return await service.Create(entity)
            ? CreatedAtAction(nameof(GetById), new { id = entity.UsuarioId }, entity.ToDto())
            : NotFound();
    }

    [HttpGet]
    public async Task<IActionResult> Get() => Ok((await service.Read()).Select(entity => entity.ToDto()));

    [HttpGet("{id}")]
    public async Task<IActionResult> GetById(int id)
    {
        var entity = await service.ReadOne(id);
        return entity is null ? NotFound() : Ok(entity.ToDto());
    }

    [HttpDelete("{id}")]
    public async Task<IActionResult> Delete(int id)
        => await service.Delete(id) ? Ok() : NotFound();

    [HttpPut("{id}")]
    public async Task<IActionResult> Put(int id, [FromBody] UsuarioUpdateDto dto)
        => await service.Update(id, dto.ToEntity()) ? Ok() : NotFound();
}
