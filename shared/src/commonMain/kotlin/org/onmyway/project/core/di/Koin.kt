package org.onmyway.project.core.di

import org.koin.core.context.startKoin
import org.koin.dsl.KoinAppDeclaration
import org.koin.dsl.module
import org.onmyway.project.core.config.AppConfig

fun initKoin(config: AppConfig, appDeclaration: KoinAppDeclaration = {}) = startKoin {
    appDeclaration()
    modules(module { single { config } } + appModules)
}
