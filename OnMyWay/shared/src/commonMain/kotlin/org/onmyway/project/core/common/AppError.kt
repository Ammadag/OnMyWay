package org.onmyway.project.core.common

sealed interface AppError {
    data class Network(val message: String? = null, val statusCode: Int? = null, val exception: Throwable? = null) : AppError
    data class Database(val exception: Throwable? = null) : AppError
    data class Unknown(val message: String? = null, val exception: Throwable? = null) : AppError
    data object Offline : AppError
    data class Conflict(val message: String) : AppError
    data class ServerRejected(val code: String?, val message: String) : AppError
    data class Auth(val message: String) : AppError
    data object AccessDenied : AppError
    data object NotFound : AppError
    data class Validation(val errors: Map<String, String>) : AppError
}
