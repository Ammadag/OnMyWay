package org.onmyway.project.core.di

import org.koin.dsl.module

val repositoryModule = module {
    // Repository implementations will be added here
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
