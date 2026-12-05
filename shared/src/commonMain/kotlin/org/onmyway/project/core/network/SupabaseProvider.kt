package org.onmyway.project.core.network

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.FlowType
import io.github.jan.supabase.compose.auth.ComposeAuth
import io.github.jan.supabase.compose.auth.googleNativeLogin
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.functions.Functions
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.realtime.Realtime
import io.github.jan.supabase.storage.Storage
import org.onmyway.project.core.config.AppConfig

object SupabaseProvider {
    const val AUTH_SCHEME = "onmyway"
    const val AUTH_HOST = "login-callback"

    fun create(config: AppConfig): SupabaseClient = createSupabaseClient(
        supabaseUrl = config.supabaseUrl,
        supabaseKey = config.supabaseAnonKey,
    ) {
        install(Auth) {
            scheme = AUTH_SCHEME
            host = AUTH_HOST
            flowType = FlowType.PKCE
        }
        install(ComposeAuth) {
            if (config.nativeGoogleSignIn) {
                googleNativeLogin(serverClientId = config.googleWebClientId)
            }
            // appleNativeLogin() — added when the Apple provider is configured
        }
        install(Postgrest)
        install(Realtime)
        install(Storage)
        install(Functions)
    }
}
