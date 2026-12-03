package org.onmyway.project.data.sync

interface SyncScheduler {
    fun schedulePeriodic()
    fun requestImmediate()
}
