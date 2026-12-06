package org.onmyway.project

import android.app.Application
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.onmyway.project.core.config.AppConfig
import org.onmyway.project.core.di.initKoin
import org.onmyway.project.push.NotificationChannels

class OnMyWayApp : Application() {
    override fun onCreate() {
        super.onCreate()
        initFirebase()
        NotificationChannels.create(this)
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

    /** Push only: values come from androidApp/google-services.json at build time. Skipped when it is missing. */
    private fun initFirebase() {
        if (BuildConfig.FIREBASE_APP_ID.isBlank() || FirebaseApp.getApps(this).isNotEmpty()) return
        FirebaseApp.initializeApp(
            this,
            FirebaseOptions.Builder()
                .setApplicationId(BuildConfig.FIREBASE_APP_ID)
                .setApiKey(BuildConfig.FIREBASE_API_KEY)
                .setProjectId(BuildConfig.FIREBASE_PROJECT_ID)
                .setGcmSenderId(BuildConfig.FIREBASE_SENDER_ID)
                .build(),
        )
    }
}
