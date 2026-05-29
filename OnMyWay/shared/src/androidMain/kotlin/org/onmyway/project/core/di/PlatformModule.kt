package org.onmyway.project.core.di

import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module
import org.onmyway.project.core.datastore.DataStoreFactory

actual val platformModule = module {
    single { DataStoreFactory(androidContext()) }
}
