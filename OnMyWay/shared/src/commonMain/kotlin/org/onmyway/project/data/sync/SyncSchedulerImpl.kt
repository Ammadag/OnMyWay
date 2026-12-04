package org.onmyway.project.data.sync

class SyncSchedulerImpl(
    private val coordinator: SyncCoordinator,
) : SyncScheduler {
    override fun schedulePeriodic() {
        // TODO(sync-background)
    }

    override fun requestImmediate() {
        coordinator.requestSync()
    }
}
