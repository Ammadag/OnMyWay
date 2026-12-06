package org.onmyway.project.core.di

import org.onmyway.project.core.push.AndroidPushTokenProvider
import org.onmyway.project.domain.service.PushTokenProvider
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module
import org.onmyway.project.core.datastore.DATASTORE_FILE_NAME
import org.onmyway.project.core.datastore.createDataStore
import org.onmyway.project.core.location.AndroidLocationProvider
import org.onmyway.project.core.network.AndroidNetworkMonitor
import org.onmyway.project.core.network.NetworkMonitor
import org.onmyway.project.data.sync.AndroidPlatformSyncScheduler
import org.onmyway.project.data.sync.PlatformSyncScheduler
import org.onmyway.project.domain.service.LocationProvider

actual val platformModule = module {
    single<DataStore<Preferences>> {
        createDataStore {
            androidContext().filesDir.resolve(DATASTORE_FILE_NAME).absolutePath
        }
    }
    single<NetworkMonitor> { AndroidNetworkMonitor(androidContext()) }
    single<LocationProvider> { AndroidLocationProvider(androidContext()) }
    single<PushTokenProvider> { AndroidPushTokenProvider(androidContext()) }
    single<PlatformSyncScheduler> { AndroidPlatformSyncScheduler(androidContext()) }
}
