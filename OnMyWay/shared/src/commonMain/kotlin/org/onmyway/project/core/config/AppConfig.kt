package org.onmyway.project.core.config

data class AppConfig(
    val supabaseUrl: String,
    val supabaseAnonKey: String,
    val googleWebClientId: String,
    val appleSignInEnabled: Boolean = false, // Apple provider is not configured yet
)
