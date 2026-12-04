package org.onmyway.project.core.di

import org.onmyway.project.core.config.AppConfig

fun initKoinIos(supabaseUrl: String, supabaseAnonKey: String, googleWebClientId: String) =
    initKoin(AppConfig(supabaseUrl, supabaseAnonKey, googleWebClientId))
