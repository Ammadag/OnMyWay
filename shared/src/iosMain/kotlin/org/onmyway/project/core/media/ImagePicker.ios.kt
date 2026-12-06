package org.onmyway.project.core.media

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

@Composable
actual fun rememberImagePicker(onPicked: (ByteArray?) -> Unit): () -> Unit {
    return remember {
        {
            onPicked(null)
        }
    }
}

actual fun compressForUpload(bytes: ByteArray): ByteArray {
    return bytes
}
