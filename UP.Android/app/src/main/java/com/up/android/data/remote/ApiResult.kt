package com.up.android.data.remote

/**
 * Clasificación semántica de errores de API para que la UI decida navegación o alertas.
 */
enum class ApiErrorType {
    Unauthorized,
    Forbidden,
    Validation,
    NotFound,
    Conflict,
    Network,
    Server,
    Unknown
}

/**
 * Representa el resultado controlado de una llamada a la API REST.
 */
sealed interface ApiResult<out T> {
    data class Success<T>(val data: T) : ApiResult<T>
    data class Error(
        val message: String,
        val code: Int? = null,
        val errorType: ApiErrorType = ApiErrorType.Unknown
    ) : ApiResult<Nothing>
}
