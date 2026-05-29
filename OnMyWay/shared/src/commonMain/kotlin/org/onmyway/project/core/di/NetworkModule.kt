package org.onmyway.project.core.di

import io.github.jan-tennert.supabase.SupabaseClient
import io.ktor.client.HttpClient
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json
import org.koin.dsl.module
import org.onmyway.project.core.network.SupabaseProvider

val networkModule = module {
    single {
        Json {
            ignoreUnknownKeys = true
            prettyPrint = true
            isLenient = true
        }
    }
    
    single {
        HttpClient {
            install(ContentNegotiation) {
                json(get())
            }
        }
    }
    
    single<SupabaseClient> {
        SupabaseProvider.create(
            url = "https://your-project-url.supabase.co", // Should be from build config
            key = "your-anon-key" // Should be from build config
        )
    }
}
