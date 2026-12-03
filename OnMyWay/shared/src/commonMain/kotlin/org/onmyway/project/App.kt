package org.onmyway.project

import androidx.compose.runtime.Composable
import org.onmyway.project.core.designsystem.theme.OnMyWayTheme
import org.onmyway.project.navigation.AppNavHost

@Composable
fun App() {
    OnMyWayTheme {
        AppNavHost()
    }
}
