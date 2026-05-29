package org.onmyway.project.core.di

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask
import org.koin.dsl.module
import org.onmyway.project.core.database.AppDatabase
import org.onmyway.project.core.database.AppDatabaseConstructor

actual val databaseModule = module {
    single<AppDatabase> {
        val documentDirectory = NSFileManager.defaultManager.URLForDirectory(
            directory = NSDocumentDirectory,
            inDomain = NSUserDomainMask,
            appropriateForURL = null,
            create = false,
            error = null,
        )
        val path = documentDirectory?.path + "/onmyway.db"
        Room.databaseBuilder<AppDatabase>(
            name = path,
            factory =  { AppDatabaseConstructor.initialize() }
        )
        .setDriver(BundledSQLiteDriver())
        .build()
    }
}
