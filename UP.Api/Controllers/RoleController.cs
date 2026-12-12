using Microsoft.AspNetCore.Mvc;
using Microsoft.AspNetCore.Authorization;
using UP.Api.DTOs;
using UP.Application.Service;
using UP.Infrastructure.Entities;

namespace UP.Api.Controllers;

[Route("api/[controller]")]
[ApiController]
[Authorize(Roles = "Administrador")]
public class RoleController(RoleSrv service) : ControllerBase
{
    [HttpPost]
    public async Task<IActionResult> Post([FromBody] RoleDto dto)
    {
        var entity = dto.ToEntity();
        return await service.Create(entity)
            ? CreatedAtAction(nameof(GetById), new { id = entity.RolId }, entity.ToDto())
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
    public async Task<IActionResult> Put(int id, [FromBody] RoleDto dto)
        => await service.Update(id, dto.ToEntity()) ? Ok() : NotFound();
}
