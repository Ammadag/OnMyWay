package org.onmyway.project.core.location

import androidx.compose.runtime.Composable

/** Returns a function that asks for coarse location permission (if needed) and reports the result. */
@Composable
expect fun rememberLocationPermissionRequest(onResult: (granted: Boolean) -> Unit): () -> Unit
