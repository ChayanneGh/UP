package com.up.android.data.remote

/**
 * Representa el resultado controlado de una llamada a la API REST.
 */
sealed interface ApiResult<out T> {
    data class Success<T>(val data: T) : ApiResult<T>
    data class Error(val message: String, val code: Int? = null) : ApiResult<Nothing>
}
