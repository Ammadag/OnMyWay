package org.onmyway.project

import android.app.Application
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.onmyway.project.core.config.AppConfig
import org.onmyway.project.core.di.initKoin

class OnMyWayApp : Application() {
    override fun onCreate() {
        super.onCreate()
        initKoin(
            config = AppConfig(
                supabaseUrl = BuildConfig.SUPABASE_URL,
                supabaseAnonKey = BuildConfig.SUPABASE_ANON_KEY,
                googleWebClientId = BuildConfig.GOOGLE_WEB_CLIENT_ID
            )
        ) {
            androidLogger()
            androidContext(this@OnMyWayApp)
        }
    }
}
