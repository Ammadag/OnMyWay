package org.onmyway.project

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import org.koin.compose.koinInject
import org.onmyway.project.core.designsystem.theme.OnMyWayTheme
import org.onmyway.project.data.sync.RealtimeCoordinator
import org.onmyway.project.data.sync.SyncCoordinator
import org.onmyway.project.navigation.AppNavHost

@Composable
fun App() {
    val syncCoordinator = koinInject<SyncCoordinator>()
    val realtimeCoordinator = koinInject<RealtimeCoordinator>()

    LaunchedEffect(Unit) {
        syncCoordinator.start()
        realtimeCoordinator.start()
    }

    OnMyWayTheme {
        AppNavHost()
    }
}
