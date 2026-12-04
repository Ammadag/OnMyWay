package org.onmyway.project.core.di

import org.onmyway.project.core.config.AppConfig

fun initKoinIos(supabaseUrl: String, supabaseAnonKey: String, googleWebClientId: String) =
    initKoin(
        AppConfig(
            supabaseUrl = supabaseUrl,
            supabaseAnonKey = supabaseAnonKey,
            googleWebClientId = googleWebClientId,
            nativeGoogleSignIn = false, // iOS: browser sign-in until the GoogleSignIn SDK is set up
        )
    )
