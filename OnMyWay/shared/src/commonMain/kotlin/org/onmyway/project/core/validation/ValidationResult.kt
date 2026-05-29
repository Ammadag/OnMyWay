package org.onmyway.project.core.validation

sealed interface ValidationResult {
    data object Valid : ValidationResult
    data class Invalid(val errors: Map<String, String>) : ValidationResult
}
