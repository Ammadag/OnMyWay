package org.onmyway.project.core.network

import io.github.jan.supabase.exceptions.HttpRequestException
import io.github.jan.supabase.exceptions.RestException
import org.onmyway.project.core.common.AppError

fun Throwable.toAppError(): AppError = when (this) {
    is HttpRequestException -> AppError.Offline
    is RestException -> when (statusCode) {
        401 -> AppError.Auth(error)
        403 -> AppError.AccessDenied
        404 -> AppError.NotFound
        409 -> AppError.Conflict(error)
        422 -> AppError.Validation(mapOf("server" to error))
        else -> AppError.Network(error, statusCode)
    }
    else -> AppError.Unknown(message ?: this::class.simpleName.orEmpty(), this)
}
