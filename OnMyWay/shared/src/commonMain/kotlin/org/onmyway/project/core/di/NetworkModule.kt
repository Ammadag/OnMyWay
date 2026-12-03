package org.onmyway.project.core.di

import io.github.jan.supabase.SupabaseClient
import kotlinx.serialization.json.Json
import org.koin.dsl.module
import org.onmyway.project.core.config.AppConfig
import org.onmyway.project.core.network.SupabaseProvider

val networkModule = module {
    single {
        Json {
            ignoreUnknownKeys = true
            prettyPrint = false
            isLenient = false
            encodeDefaults = true
        }
    }

    single<SupabaseClient> {
        val config = get<AppConfig>()
        SupabaseProvider.create(
            url = config.supabaseUrl,
            key = config.supabaseAnonKey
        )
    }
}
