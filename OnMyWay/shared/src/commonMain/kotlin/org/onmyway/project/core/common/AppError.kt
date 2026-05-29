package org.onmyway.project.core.common

sealed interface AppError {
    data class Network(val message: String, val code: Int? = null) : AppError
    data class Database(val message: String) : AppError
    data class Auth(val message: String) : AppError
    data class Validation(val errors: Map<String, String>) : AppError
    data class Unknown(val message: String, val throwable: Throwable? = null) : AppError
    data object NotFound : AppError
    data object AccessDenied : AppError
}
