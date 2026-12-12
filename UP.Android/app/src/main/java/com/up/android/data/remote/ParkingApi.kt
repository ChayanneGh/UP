package com.up.android.data.remote

import com.up.android.data.model.EstacionamientoDto
import com.up.android.data.model.LoginRequest
import com.up.android.data.model.LoginResponse
import com.up.android.data.model.NiveleDto
import com.up.android.data.model.ReservacioneDto
import com.up.android.data.model.VehiculoDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

interface ParkingApi {

    @POST("api/Usuario/login")
    suspend fun iniciarSesion(
        @Body request: LoginRequest
    ): Response<LoginResponse>

    @GET("api/Estacionamiento")
    suspend fun obtenerEstacionamientos(): Response<List<EstacionamientoDto>>

    @GET("api/Estacionamiento/{id}")
    suspend fun obtenerEstacionamiento(
        @Path("id") id: Int
    ): Response<EstacionamientoDto>

    @GET("api/Nivele")
    suspend fun obtenerNiveles(): Response<List<NiveleDto>>

    @GET("api/Nivele/{id}")
    suspend fun obtenerNivel(
        @Path("id") id: Int
    ): Response<NiveleDto>

    @GET("api/Vehiculo")
    suspend fun obtenerVehiculos(): Response<List<VehiculoDto>>

    @GET("api/Vehiculo/{id}")
    suspend fun obtenerVehiculo(
        @Path("id") id: Int
    ): Response<VehiculoDto>

    @POST("api/Reservacione")
    suspend fun crearReserva(
        @Body reserva: ReservacioneDto
    ): Response<ReservacioneDto>

    @GET("api/Reservacione")
    suspend fun obtenerReservas(): Response<List<ReservacioneDto>>

    @GET("api/Reservacione/{id}")
    suspend fun obtenerReserva(
        @Path("id") id: Int
    ): Response<ReservacioneDto>

    @PUT("api/Reservacione/{id}")
    suspend fun actualizarReserva(
        @Path("id") id: Int,
        @Body reserva: ReservacioneDto
    ): Response<Unit>

    @DELETE("api/Reservacione/{id}")
    suspend fun cancelarReserva(
        @Path("id") id: Int
    ): Response<Unit>
}
