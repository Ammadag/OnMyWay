package org.onmyway.project.core.di

import org.onmyway.project.core.push.IosPushTokenProvider
import org.onmyway.project.domain.service.PushTokenProvider
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import kotlinx.cinterop.ExperimentalForeignApi
import org.koin.dsl.module
import org.onmyway.project.core.datastore.DATASTORE_FILE_NAME
import org.onmyway.project.core.datastore.createDataStore
import org.onmyway.project.core.location.IosLocationProvider
import org.onmyway.project.core.network.IosNetworkMonitor
import org.onmyway.project.core.network.NetworkMonitor
import org.onmyway.project.data.sync.IosPlatformSyncScheduler
import org.onmyway.project.data.sync.PlatformSyncScheduler
import org.onmyway.project.domain.service.LocationProvider
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask

@OptIn(ExperimentalForeignApi::class)
actual val platformModule = module {
    single<DataStore<Preferences>> {
        createDataStore {
            val documentDirectory = NSFileManager.defaultManager.URLForDirectory(
                directory = NSDocumentDirectory,
                inDomain = NSUserDomainMask,
                appropriateForURL = null,
                create = false,
                error = null
            )
            (documentDirectory?.path ?: "") + "/" + DATASTORE_FILE_NAME
        }
    }
    single<NetworkMonitor> { IosNetworkMonitor() }
    single<LocationProvider> { IosLocationProvider() }
    single<PushTokenProvider> { IosPushTokenProvider() }
    single<PlatformSyncScheduler> { IosPlatformSyncScheduler() }
}
