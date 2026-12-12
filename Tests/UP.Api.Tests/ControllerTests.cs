using Microsoft.AspNetCore.Mvc;
using Microsoft.AspNetCore.Authorization;
using Moq;
using UP.Api.Controllers;
using UP.Api.DTOs;
using UP.Application.Service;
using UP.Infrastructure.Entities;

namespace UP.Api.Tests;

public class EntradaControllerTests
{
    private static readonly EntradaDto Dto = new(1, DateTime.UtcNow, 2, 3, "ABC123", true);

    [Fact]
    public async Task Get_Returns200AndDtos()
    {
        var service = new Mock<EntradaSrv>(null!);
        service.Setup(x => x.Read()).ReturnsAsync([Dto.ToEntity()]);
        var result = await new EntradaController(service.Object).Get();
        var ok = Assert.IsType<OkObjectResult>(result);
        Assert.Equal(200, ok.StatusCode);
        Assert.IsAssignableFrom<IEnumerable<EntradaDto>>(ok.Value);
    }

    [Fact]
    public async Task GetById_WhenMissing_Returns404()
    {
        var service = new Mock<EntradaSrv>(null!);
        service.Setup(x => x.ReadOne(1)).ReturnsAsync((Entrada?)null);
        var result = await new EntradaController(service.Object).GetById(1);
        Assert.IsType<NotFoundResult>(result);
    }

    [Fact]
    public async Task GetById_WhenFound_Returns200AndDto()
    {
        var service = new Mock<EntradaSrv>(null!);
        service.Setup(x => x.ReadOne(1)).ReturnsAsync(Dto.ToEntity());
        var result = await new EntradaController(service.Object).GetById(1);
        var ok = Assert.IsType<OkObjectResult>(result);
        Assert.Equal(Dto, Assert.IsType<EntradaDto>(ok.Value));
    }

    [Fact]
    public async Task Post_WhenCreated_Returns201()
    {
        var service = new Mock<EntradaSrv>(null!);
        service.Setup(x => x.Create(It.IsAny<Entrada>())).ReturnsAsync(true);
        var result = await new EntradaController(service.Object).Post(Dto);
        var created = Assert.IsType<CreatedAtActionResult>(result);
        Assert.Equal(201, created.StatusCode);
        Assert.IsType<EntradaDto>(created.Value);
    }

    [Fact]
    public async Task Post_WhenServiceCannotCreate_Returns404()
    {
        var service = new Mock<EntradaSrv>(null!);
        service.Setup(x => x.Create(It.IsAny<Entrada>())).ReturnsAsync(false);
        var result = await new EntradaController(service.Object).Post(Dto);
        Assert.IsType<NotFoundResult>(result);
    }

    [Fact]
    public async Task Put_WhenUpdated_Returns200()
    {
        var service = new Mock<EntradaSrv>(null!);
        service.Setup(x => x.Update(1, It.IsAny<Entrada>())).ReturnsAsync(true);
        var result = await new EntradaController(service.Object).Put(1, Dto);
        Assert.Equal(200, Assert.IsType<OkResult>(result).StatusCode);
    }

    [Fact]
    public async Task Put_WhenMissing_Returns404()
    {
        var service = new Mock<EntradaSrv>(null!);
        service.Setup(x => x.Update(1, It.IsAny<Entrada>())).ReturnsAsync(false);
        var result = await new EntradaController(service.Object).Put(1, Dto);
        Assert.IsType<NotFoundResult>(result);
    }

    [Fact]
    public async Task Delete_WhenDeleted_Returns200()
    {
        var service = new Mock<EntradaSrv>(null!);
        service.Setup(x => x.Delete(1)).ReturnsAsync(true);
        var result = await new EntradaController(service.Object).Delete(1);
        Assert.Equal(200, Assert.IsType<OkResult>(result).StatusCode);
    }

    [Fact]
    public async Task Delete_WhenMissing_Returns404()
    {
        var service = new Mock<EntradaSrv>(null!);
        service.Setup(x => x.Delete(1)).ReturnsAsync(false);
        var result = await new EntradaController(service.Object).Delete(1);
        Assert.IsType<NotFoundResult>(result);
    }
}

public class OtherControllersPostTests
{
    [Fact]
    public async Task Estacionamiento_Post_Returns201()
    {
        var service = new Mock<EstacionamientoSrv>(null!);
        service.Setup(x => x.Create(It.IsAny<Estacionamiento>())).ReturnsAsync(true);
        var result = await new EstacionamientoController(service.Object).Post(new(1, 1, true));
        Assert.Equal(201, Assert.IsType<CreatedAtActionResult>(result).StatusCode);
    }

    [Fact]
    public async Task Nivele_Post_Returns201()
    {
        var service = new Mock<NiveleSrv>(null!);
        service.Setup(x => x.Create(It.IsAny<Nivele>())).ReturnsAsync(true);
        var result = await new NiveleController(service.Object).Post(new(1, 10, "Nivel 1"));
        Assert.Equal(201, Assert.IsType<CreatedAtActionResult>(result).StatusCode);
    }

    [Fact]
    public async Task Reservacione_Post_Returns201()
    {
        var service = new Mock<ReservacioneSrv>(null!);
        service.Setup(x => x.Create(It.IsAny<Reservacione>())).ReturnsAsync(true);
        var result = await new ReservacioneController(service.Object).Post(new(1, 1, 1));
        Assert.Equal(201, Assert.IsType<CreatedAtActionResult>(result).StatusCode);
    }

    [Fact]
    public async Task Role_Post_Returns201()
    {
        var service = new Mock<RoleSrv>(null!);
        service.Setup(x => x.Create(It.IsAny<Role>())).ReturnsAsync(true);
        var result = await new RoleController(service.Object).Post(new(1, "Admin"));
        Assert.Equal(201, Assert.IsType<CreatedAtActionResult>(result).StatusCode);
    }

    [Fact]
    public async Task Salida_Post_Returns201()
    {
        var service = new Mock<SalidaSrv>(null!);
        service.Setup(x => x.Create(It.IsAny<Salida>())).ReturnsAsync(true);
        var result = await new SalidaController(service.Object).Post(new(1, DateTime.UtcNow, 1));
        Assert.Equal(201, Assert.IsType<CreatedAtActionResult>(result).StatusCode);
    }

    [Fact]
    public async Task Tarifa_Post_Returns201()
    {
        var service = new Mock<TarifaSrv>(null!);
        service.Setup(x => x.Create(It.IsAny<Tarifa>())).ReturnsAsync(true);
        var result = await new TarifaController(service.Object).Post(new(1, 10, 50, DateTime.UtcNow, true));
        Assert.Equal(201, Assert.IsType<CreatedAtActionResult>(result).StatusCode);
    }

    [Fact]
    public async Task TiposVehiculo_Post_Returns201()
    {
        var service = new Mock<TiposVehiculoSrv>(null!);
        service.Setup(x => x.Create(It.IsAny<TiposVehiculo>())).ReturnsAsync(true);
        var result = await new TiposVehiculoController(service.Object).Post(new(1, "Sedan"));
        Assert.Equal(201, Assert.IsType<CreatedAtActionResult>(result).StatusCode);
    }

    [Fact]
    public async Task Transaccione_Post_Returns201()
    {
        var service = new Mock<TransaccioneSrv>(null!);
        service.Setup(x => x.Create(It.IsAny<Transaccione>())).ReturnsAsync(true);
        var result = await new TransaccioneController(service.Object).Post(new(1, 1, 1, 1, 1, 20, DateTime.UtcNow));
        Assert.Equal(201, Assert.IsType<CreatedAtActionResult>(result).StatusCode);
    }

    [Fact]
    public async Task Usuario_Post_Returns201()
    {
        var service = new Mock<UsuarioSrv>(null!, null!);
        service.Setup(x => x.Create(It.IsAny<Usuario>())).ReturnsAsync(true);
        var result = await new UsuarioController(service.Object).Post(new(1, "Ana", "RNE", "809", "ana@test.com", "secret", true));
        Assert.Equal(201, Assert.IsType<CreatedAtActionResult>(result).StatusCode);
    }

    [Fact]
    public void Login_AllowsAnonymousAccess()
    {
        var method = typeof(UsuarioController).GetMethod(nameof(UsuarioController.Login));
        Assert.NotNull(method);
        Assert.NotNull(method!.GetCustomAttributes(typeof(AllowAnonymousAttribute), inherit: true).SingleOrDefault());
    }

    [Fact]
    public void UsuarioController_RequiresAdministratorForManagement()
    {
        var attribute = typeof(UsuarioController)
            .GetCustomAttributes(typeof(AuthorizeAttribute), inherit: true)
            .Cast<AuthorizeAttribute>()
            .Single();

        Assert.Equal("Administrador", attribute.Roles);
    }

    [Fact]
    public async Task Vehiculo_Post_Returns201()
    {
        var service = new Mock<VehiculoSrv>(null!);
        service.Setup(x => x.Create(It.IsAny<Vehiculo>())).ReturnsAsync(true);
        var result = await new VehiculoController(service.Object).Post(new(1, 1, "ABC123", 1));
        Assert.Equal(201, Assert.IsType<CreatedAtActionResult>(result).StatusCode);
    }
}
