package org.onmyway.project.data.sync

class SyncSchedulerImpl(
    private val coordinator: SyncCoordinator,
    private val platformScheduler: PlatformSyncScheduler,
) : SyncScheduler {

    override fun schedulePeriodic() {
        platformScheduler.schedulePeriodic()
    }

    override fun requestImmediate() {
        coordinator.requestSync()
    }
}
