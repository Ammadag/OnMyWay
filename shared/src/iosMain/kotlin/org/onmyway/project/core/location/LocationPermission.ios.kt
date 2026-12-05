package org.onmyway.project.core.location

import androidx.compose.runtime.Composable

@Composable
actual fun rememberLocationPermissionRequest(onResult: (granted: Boolean) -> Unit): () -> Unit = {
    onResult(true)
}
