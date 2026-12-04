package org.onmyway.project

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import org.koin.compose.koinInject
import org.onmyway.project.core.designsystem.theme.OnMyWayTheme
import org.onmyway.project.data.sync.SyncCoordinator
import org.onmyway.project.navigation.AppNavHost

@Composable
fun App() {
    val syncCoordinator = koinInject<SyncCoordinator>()
    LaunchedEffect(Unit) {
        syncCoordinator.start()
    }

    OnMyWayTheme {
        AppNavHost()
    }
}
