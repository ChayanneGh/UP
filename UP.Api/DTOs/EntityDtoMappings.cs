using UP.Infrastructure.Entities;

namespace UP.Api.DTOs;

public static class EntityDtoMappings
{
    public static EntradaDto ToDto(this Entrada entity) =>
        new(entity.EntradaId, entity.HoraEntrada, entity.EstacionamientoId, entity.UsuarioId, entity.Placa, entity.Estado);

    public static Entrada ToEntity(this EntradaDto dto) => new()
    {
        EntradaId = dto.EntradaId,
        HoraEntrada = dto.HoraEntrada,
        EstacionamientoId = dto.EstacionamientoId,
        UsuarioId = dto.UsuarioId,
        Placa = dto.Placa,
        Estado = dto.Estado
    };

    public static EstacionamientoDto ToDto(this Estacionamiento entity) =>
        new(entity.EstacionamientoId, entity.NivelId, entity.Estado);

    public static Estacionamiento ToEntity(this EstacionamientoDto dto) => new()
    {
        EstacionamientoId = dto.EstacionamientoId,
        NivelId = dto.NivelId,
        Estado = dto.Estado
    };

    public static NiveleDto ToDto(this Nivele entity) =>
        new(entity.NivelId, entity.Capacidad, entity.Nombre);

    public static Nivele ToEntity(this NiveleDto dto) => new()
    {
        NivelId = dto.NivelId,
        Capacidad = dto.Capacidad,
        Nombre = dto.Nombre
    };

    public static ReservacioneDto ToDto(this Reservacione entity) =>
        new(entity.ReservacionId, entity.EstacionamientoId, entity.UsuarioId);

    public static Reservacione ToEntity(this ReservacioneDto dto) => new()
    {
        ReservacionId = dto.ReservacionId,
        EstacionamientoId = dto.EstacionamientoId,
        UsuarioId = dto.UsuarioId
    };

    public static RoleDto ToDto(this Role entity) =>
        new(entity.RolId, entity.Nombre);

    public static Role ToEntity(this RoleDto dto) => new()
    {
        RolId = dto.RolId,
        Nombre = dto.Nombre
    };

    public static SalidaDto ToDto(this Salida entity) =>
        new(entity.SalidaId, entity.HoraSalida, entity.EntradaId);

    public static Salida ToEntity(this SalidaDto dto) => new()
    {
        SalidaId = dto.SalidaId,
        HoraSalida = dto.HoraSalida,
        EntradaId = dto.EntradaId
    };

    public static TarifaDto ToDto(this Tarifa entity) =>
        new(entity.TarifaId, entity.TarifaHora, entity.TarifaDia, entity.VigenciaInicio, entity.EsActiva);

    public static Tarifa ToEntity(this TarifaDto dto) => new()
    {
        TarifaId = dto.TarifaId,
        TarifaHora = dto.TarifaHora,
        TarifaDia = dto.TarifaDia,
        VigenciaInicio = dto.VigenciaInicio,
        EsActiva = dto.EsActiva
    };

    public static TiposVehiculoDto ToDto(this TiposVehiculo entity) =>
        new(entity.TipoVehiculoId, entity.Nombre);

    public static TiposVehiculo ToEntity(this TiposVehiculoDto dto) => new()
    {
        TipoVehiculoId = dto.TipoVehiculoId,
        Nombre = dto.Nombre
    };

    public static TransaccioneDto ToDto(this Transaccione entity) =>
        new(entity.TransaccionId, entity.TarifaId, entity.EntradaId, entity.SalidaId, entity.UsuarioId, entity.Monto, entity.Fecha);

    public static Transaccione ToEntity(this TransaccioneDto dto) => new()
    {
        TransaccionId = dto.TransaccionId,
        TarifaId = dto.TarifaId,
        EntradaId = dto.EntradaId,
        SalidaId = dto.SalidaId,
        UsuarioId = dto.UsuarioId,
        Monto = dto.Monto,
        Fecha = dto.Fecha
    };

    public static UsuarioDto ToDto(this Usuario entity) =>
        new(entity.UsuarioId, entity.RolId, entity.Nombre, entity.Rne, entity.Telefono, entity.Correo, entity.EsActivo);

    public static Usuario ToEntity(this UsuarioCreateDto dto) => new()
    {
        RolId = dto.RolId,
        Nombre = dto.Nombre,
        Rne = dto.Rne,
        Telefono = dto.Telefono,
        Correo = dto.Correo,
        Contrasena = dto.Contrasena,
        EsActivo = dto.EsActivo
    };

    public static Usuario ToEntity(this UsuarioUpdateDto dto) => new()
    {
        Nombre = dto.Nombre,
        Rne = dto.Rne,
        Telefono = dto.Telefono,
        Correo = dto.Correo,
        Contrasena = dto.Contrasena ?? string.Empty,
        EsActivo = dto.EsActivo
    };

    public static VehiculoDto ToDto(this Vehiculo entity) =>
        new(entity.VehiculoId, entity.PropietarioId, entity.Placa, entity.TipoVehiculoId);

    public static Vehiculo ToEntity(this VehiculoDto dto) => new()
    {
        VehiculoId = dto.VehiculoId,
        PropietarioId = dto.PropietarioId,
        Placa = dto.Placa,
        TipoVehiculoId = dto.TipoVehiculoId
    };
}
