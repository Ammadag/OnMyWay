package org.onmyway.project.core.di

import org.koin.dsl.module

// Database module will be partially platform specific
expect val databaseModule: org.koin.core.module.Module
