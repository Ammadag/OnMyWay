package org.onmyway.project.core.di

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlin.time.Clock
import org.koin.dsl.module
import org.onmyway.project.core.common.DefaultDispatchersProvider
import org.onmyway.project.core.common.DispatchersProvider
import org.onmyway.project.core.common.IdGenerator
import org.onmyway.project.core.common.UuidIdGenerator
import org.onmyway.project.core.datastore.SettingsDataStore

val coreModule = module {
    single<DispatchersProvider> { DefaultDispatchersProvider() }
    single<IdGenerator> { UuidIdGenerator() }
    single<Clock> { Clock.System }
    single { SettingsDataStore(get()) }
    single<CoroutineScope> { CoroutineScope(SupervisorJob() + Dispatchers.Default) }
}
