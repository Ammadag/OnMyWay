package org.onmyway.project.core.di

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module
import org.onmyway.project.core.database.AppDatabase

actual val databaseModule = module {
    single<AppDatabase> {
        val dbFile = androidContext().getDatabasePath("onmyway.db")
        Room.databaseBuilder<AppDatabase>(
            context = androidContext(),
            name = dbFile.absolutePath
        )
        .setDriver(BundledSQLiteDriver())
        .build()
    }
}
