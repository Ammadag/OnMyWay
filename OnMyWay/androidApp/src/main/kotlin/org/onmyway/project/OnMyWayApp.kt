package org.onmyway.project

import android.app.Application
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.onmyway.project.core.di.initKoin

class OnMyWayApp : Application() {
    override fun onCreate() {
        super.onCreate()
        initKoin {
            androidLogger()
            androidContext(this@OnMyWayApp)
        }
    }
}
