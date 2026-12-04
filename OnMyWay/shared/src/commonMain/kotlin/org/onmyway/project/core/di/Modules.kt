package org.onmyway.project.core.di

import kotlin.time.Clock
import org.koin.dsl.module
import org.onmyway.project.core.database.AppDatabase
import org.onmyway.project.data.local.LocalDataCleaner
import org.onmyway.project.data.remote.AreaRemoteDataSource
import org.onmyway.project.data.remote.ProfileRemoteDataSource
import org.onmyway.project.data.remote.SupabaseAreaRemoteDataSource
import org.onmyway.project.data.remote.SupabaseProfileRemoteDataSource
import org.onmyway.project.data.repository.AreaRepositoryImpl
import org.onmyway.project.data.repository.AuthRepositoryImpl
import org.onmyway.project.data.repository.ProfileRepositoryImpl
import org.onmyway.project.domain.repository.AreaRepository
import org.onmyway.project.domain.repository.AuthRepository
import org.onmyway.project.domain.repository.ProfileRepository

val repositoryModule = module {
    single { get<AppDatabase>().myCommutePostDao() }
    single { get<AppDatabase>().feedDao() }
    single { get<AppDatabase>().profileDao() }
    single { get<AppDatabase>().syncOutboxDao() }
    single { get<AppDatabase>().areaDao() }
    single { LocalDataCleaner(get(), get(), get(), get()) }
    single<AuthRepository> { AuthRepositoryImpl(get(), get()) }
    single<ProfileRemoteDataSource> { SupabaseProfileRemoteDataSource(get()) }
    single<ProfileRepository> { ProfileRepositoryImpl(get(), get(), Clock.System) }
    single<AreaRemoteDataSource> { SupabaseAreaRemoteDataSource(get()) }
    single<AreaRepository> { AreaRepositoryImpl(get(), get(), Clock.System) }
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
