﻿using Microsoft.AspNetCore.Http;
using Microsoft.AspNetCore.Mvc;
using UP.Application.Service;
using UP.Api.DTOs;
using UP.Infrastructure.Entities;

namespace UP.Api.Controllers;

[Route("api/[controller]")]
[ApiController]
public class SalidaController(SalidaSrv salidaSrv) : ControllerBase
{
    [HttpPost]
    public async Task<IActionResult> Post([FromBody] SalidaDto salida)
    {
        var entity = salida.ToEntity();
        if (!await salidaSrv.Create(entity)) return NotFound();

        return CreatedAtAction(nameof(GetById), new { SalidaId = entity.SalidaId }, entity.ToDto());
    }

    [HttpGet]
    public async Task<IActionResult> Get()
    {
        var Lista = await salidaSrv.Read();

        if (Lista is null) return NotFound();

        return Ok(Lista.Select(salida => salida.ToDto()));
    }

    [HttpGet("{SalidaId}")]
    public async Task<IActionResult> GetById(int SalidaId)
    {
        var salida = await salidaSrv.ReadOne(SalidaId);

        if (salida is null) return NotFound();

        return Ok(salida.ToDto());
    }

    [HttpDelete("{SalidaId}")]
    public async Task<IActionResult> Delete(int SalidaId)
    {
        if (!await salidaSrv.Delete(SalidaId)) return NotFound();

        return Ok();
    }

    [HttpPut("{SalidaId}")]
    public async Task<IActionResult> Put(int SalidaId, [FromBody] SalidaDto salida)
    {
        if (!await salidaSrv.Update(SalidaId, salida.ToEntity())) return NotFound();

        return Ok();
    }
}