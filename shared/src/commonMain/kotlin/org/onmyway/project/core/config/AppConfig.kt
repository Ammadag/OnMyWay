package org.onmyway.project.core.config

data class AppConfig(
    val supabaseUrl: String,
    val supabaseAnonKey: String,
    val googleWebClientId: String,
    val appleSignInEnabled: Boolean = false, // Apple provider is not configured yet
    // Native Google sign-in (Credential Manager). Android only for now: on iOS it needs the
    // GoogleSignIn SDK + an iOS OAuth client, so iOS uses the browser flow (onmyway://login-callback).
    val nativeGoogleSignIn: Boolean = true,
)
