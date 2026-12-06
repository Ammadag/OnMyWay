package org.onmyway.project.core.presentation

import android.text.format.DateFormat
import org.koin.java.KoinJavaComponent.getKoin

actual fun is24HourFormat(): Boolean {
    return try {
        val context = getKoin().get<android.content.Context>()
        DateFormat.is24HourFormat(context)
    } catch (e: Exception) {
        false
    }
}
