package org.onmyway.project.core.media

import androidx.compose.runtime.Composable

@Composable
expect fun rememberImagePicker(onPicked: (ByteArray?) -> Unit): () -> Unit

expect fun compressForUpload(bytes: ByteArray): ByteArray
