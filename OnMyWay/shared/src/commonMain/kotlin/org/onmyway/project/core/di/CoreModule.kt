package org.onmyway.project.core.di

import org.koin.dsl.module
import org.onmyway.project.core.common.DefaultDispatchersProvider
import org.onmyway.project.core.common.DispatchersProvider
import org.onmyway.project.core.datastore.DataStoreFactory
import org.onmyway.project.core.datastore.SettingsDataStore

val coreModule = module {
    single<DispatchersProvider> { DefaultDispatchersProvider() }
    single { get<DataStoreFactory>().create() }
    single { SettingsDataStore(get()) }
}
