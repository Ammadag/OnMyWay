package org.onmyway.project.core.presentation

import platform.Foundation.NSDateFormatter
import platform.Foundation.NSLocale
import platform.Foundation.currentLocale

actual fun is24HourFormat(): Boolean {
    val formatter = NSDateFormatter()
    formatter.locale = NSLocale.currentLocale
    formatter.dateStyle = platform.Foundation.NSDateFormatterNoStyle
    formatter.timeStyle = platform.Foundation.NSDateFormatterShortStyle
    val formatString = formatter.dateFormat ?: ""
    return !formatString.contains("a")
}
