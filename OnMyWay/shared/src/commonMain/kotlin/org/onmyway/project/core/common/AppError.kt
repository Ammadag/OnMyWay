package org.onmyway.project.core.common

sealed interface AppError {
    data class Network(val exception: Throwable? = null) : AppError
    data class Database(val exception: Throwable? = null) : AppError
    data class Unknown(val message: String? = null) : AppError
    data object Offline : AppError
    data class Conflict(val message: String) : AppError
    data class ServerRejected(val code: String?, val message: String) : AppError
}
