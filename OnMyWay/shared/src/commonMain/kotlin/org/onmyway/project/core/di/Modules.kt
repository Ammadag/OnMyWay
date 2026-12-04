package org.onmyway.project.core.di

import org.koin.dsl.module
import org.onmyway.project.core.database.AppDatabase
import org.onmyway.project.data.local.LocalDataCleaner
import org.onmyway.project.data.repository.AuthRepositoryImpl
import org.onmyway.project.domain.repository.AuthRepository

val repositoryModule = module {
    single { get<AppDatabase>().myCommutePostDao() }
    single { get<AppDatabase>().feedDao() }
    single { get<AppDatabase>().profileDao() }
    single { get<AppDatabase>().syncOutboxDao() }
    single { LocalDataCleaner(get(), get(), get(), get()) }
    single<AuthRepository> { AuthRepositoryImpl(get(), get()) }
}

val useCaseModule = module {
    // Use cases will be added here
}

val featureModule = module {
    // ViewModels/StateHolders will be added here
}

val appModules = listOf(
    coreModule,
    databaseModule,
    networkModule,
    platformModule,
    repositoryModule,
    useCaseModule,
    featureModule
)
